package com.github.squi2rel.vp.provider.bilibili;

import com.github.squi2rel.vp.provider.IProviderSource;
import com.github.squi2rel.vp.provider.VideoInfo;
import com.github.squi2rel.vp.provider.VideoProviders;
import com.github.squi2rel.vp.video.VideoParams;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.ResourceBundle;
import java.util.HexFormat;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.github.squi2rel.vp.VideoPlayerMain.LOGGER;

public class BiliBiliVideoProvider extends BiliBiliProvider implements AutoCloseable {
    public static final String FETCH_URL = "https://api.bilibili.com/x/web-interface/view?bvid=%s";
    public static final String PLAY_URL = "https://api.bilibili.com/x/player/playurl?bvid=%s&cid=%s&qn=%s&fnver=0&fnval=%s&fourk=%s&platform=%s&high_quality=1";
    public static final Pattern REGEX = Pattern.compile("(?<=^|/)(BV[0-9A-Za-z]{10})/?(?:\\?[^#]*?p=(\\d+))?");
    // 1024 is not documented in the collected API notes, but the web endpoint needs it to expose qn=127 (8K).
    private static final int DASH_FNVAL = 16 | 128 | 1024;
    private static final int CODECID_HEVC = 12;
    private final Cache<String, VideoCache> cache = CacheBuilder.newBuilder().expireAfterWrite(10, TimeUnit.MINUTES).maximumSize(1024).build();
    private final ConcurrentMap<HttpClient, Long> clients = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicLong retryAfter = new AtomicLong();
    private final AtomicLong nextWarning = new AtomicLong();
    private final BiliBiliApiSession apiSession = new BiliBiliApiSession();
    private static final long RETRY_MILLIS = TimeUnit.SECONDS.toMillis(60);
    private static final long FALLBACK_MILLIS = TimeUnit.SECONDS.toMillis(30);
    private static final String FALLBACK_MESSAGE = ResourceBundle.getBundle("assets.videoplayer.bilibili-messages").getString("fallback");
    private static final Cache<String, List<Integer>> AVAILABLE_QUALITIES = CacheBuilder.newBuilder().expireAfterWrite(30, TimeUnit.MINUTES).maximumSize(1024).build();

    @Override
    public @Nullable CompletableFuture<VideoInfo> from(String str, IProviderSource source) {
        Matcher matcher = REGEX.matcher(str);
        if (!matcher.find()) return null;
        String bvid = matcher.group(1);
        int page = Math.max(1, matcher.group(2) != null ? Integer.parseInt(matcher.group(2)) : 1);
        String rawPath = canonicalRawPath(bvid, page);
        int qualityLimit = BiliQuality.providerLimit(source.bilibiliQualityLimit());
        String cacheKey = rawPath + "|qn=" + qualityLimit + "|auth=" + authenticationKey(authenticationCookie());
        if (closed.get()) return CompletableFuture.failedFuture(new CancellationException("provider is stopped"));
        String playerName = source.name();
        VideoCache cached = cache.getIfPresent(cacheKey);
        if (cached != null && now() < cached.expireTime) {
            return CompletableFuture.completedFuture(info(playerName, rawPath, cached));
        }
        // 冷却期间不再向同一个被拒绝的接口发请求；仍保留 BV 和分 P 给客户端。
        if (now() < retryAfter.get()) {
            return CompletableFuture.completedFuture(clientResolvableFallback(playerName, rawPath, rawPath, 0L));
        }
        return executeResolution(() -> {
            ensureActive();
            VideoCache existing = cache.getIfPresent(cacheKey);
            if (existing != null && now() < existing.expireTime) return info(playerName, rawPath, existing);
            if (now() < retryAfter.get()) return clientResolvableFallback(playerName, rawPath, rawPath, 0L);
            String title = rawPath;
            long durationMs = 0L;
            HttpClient client = openClient();
            clients.put(client, System.nanoTime() + TimeUnit.SECONDS.toNanos(30));
            try {
                ensureActive();
                JsonObject data;
                JsonObject pagePlayData = null;
                try {
                    data = requireData(fetch(client, String.format(FETCH_URL, bvid)), "view");
                } catch (BiliBiliApiException rejected) {
                    if (!rejected.rateLimited()) throw rejected;
                    retryAfter.set(now() + RETRY_MILLIS);
                    try {
                        prepareApiSession(client);
                        data = requireData(fetch(client, apiSession.signedUrl(String.format(FETCH_URL, bvid), now())), "signed-view");
                        // 签名请求确实成功才解除冷却；后续播放地址也使用同一签名会话。
                        retryAfter.set(0L);
                    } catch (CancellationException | InterruptedException cancelled) {
                        throw cancelled;
                    } catch (Exception signedError) {
                        try {
                            String html = fetch(client, "https://www.bilibili.com/video/" + rawPath);
                            data = BiliBiliWebPage.videoData(html, bvid);
                            pagePlayData = BiliBiliWebPage.playData(html);
                        } catch (Exception pageError) {
                            pageError.addSuppressed(rejected);
                            pageError.addSuppressed(signedError);
                            throw pageError;
                        }
                    }
                }
                String cid;
                if (page <= 1) {
                    cid = data.get("cid").getAsString();
                } else {
                    JsonArray pages = data.getAsJsonArray("pages");
                    if (pages == null || page > pages.size()) {
                        throw new IllegalArgumentException("Bilibili page does not exist");
                    }
                    cid = pages.get(page - 1).getAsJsonObject().get("cid").getAsString();
                }
                title = data.get("title").getAsString();
                JsonArray pages = data.getAsJsonArray("pages");
                JsonObject selectedPage = pages != null && page <= pages.size() ? pages.get(page - 1).getAsJsonObject() : data;
                durationMs = Math.max(0L, intValue(selectedPage, "duration", intValue(data, "duration", 0))) * 1000L;
                VideoMeta meta = new VideoMeta(title, cid);
                ResolvedVideo resolved;
                if (pagePlayData != null && cid.equals(string(data, "cid"))) {
                    try {
                        resolved = dashVideo(pagePlayData, bvid, rawPath, qualityLimit);
                    } catch (IllegalStateException noDash) {
                        resolved = progressiveVideo(pagePlayData, rawPath);
                    }
                } else {
                    if (now() < retryAfter.get()) throw new BiliBiliApiException(412);
                    resolved = resolvePlayUrl(client, bvid, rawPath, meta, qualityLimit);
                }
                ensureActive();
                long expire = now() + TimeUnit.HOURS.toMillis(2);
                VideoCache result = new VideoCache(meta.title(), resolved.url, expire, resolved.params, durationMs);
                cacheResult(cacheKey, result);
                return info(playerName, rawPath, result);
            } catch (CancellationException cancelled) {
                throw cancelled;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new CancellationException("Bilibili resolution interrupted");
            } catch (Exception e) {
                ensureActive();
                if (e instanceof BiliBiliApiException rejected && rejected.rateLimited()) retryAfter.set(now() + RETRY_MILLIS);
                warnFallback(rawPath, e);
                cacheResult(cacheKey, new VideoCache(title, "", now() + FALLBACK_MILLIS, NO_PARAMS, durationMs));
                return clientResolvableFallback(playerName, title, rawPath, durationMs);
            } finally {
                clients.remove(client);
                // 非阻塞关闭，停用 / 网络异常都不能等待远端连接排空。
                client.shutdownNow();
            }
        });
    }

    protected CompletableFuture<VideoInfo> executeResolution(Supplier<VideoInfo> resolver) {
        return CompletableFuture.supplyAsync(resolver);
    }

    protected HttpClient openClient() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    }

    protected HttpRequest request(String url) {
        URI uri = URI.create(url);
        if (!"https".equals(uri.getScheme()) || !Set.of("api.bilibili.com", "www.bilibili.com").contains(uri.getHost())) {
            throw new IllegalArgumentException("Untrusted Bilibili request destination");
        }
        // 服务端与客户端均使用当前解析任务刷新会话，不额外派生隐藏的票据任务。
        return makeRequest(url, false, apiSession.cookie(authenticationCookie()));
    }

    protected String authenticationCookie() {
        return clientCookie();
    }

    protected void prepareApiSession(HttpClient client) throws Exception {
        apiSession.prepare(url -> fetch(client, url), now());
    }

    protected long now() {
        return System.currentTimeMillis();
    }

    protected String fetch(HttpClient client, String url) throws Exception {
        ensureActive();
        HttpRequest request = request(url);
        long timeoutMillis = request.timeout().orElse(Duration.ofSeconds(15)).toMillis();
        Long deadline = clients.get(client);
        if (deadline != null) {
            long remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
            if (remaining < 1L) throw new TimeoutException("Bilibili resolution deadline exceeded");
            timeoutMillis = Math.min(timeoutMillis, remaining);
        }
        CompletableFuture<HttpResponse<String>> pending = client.sendAsync(request, ignored -> BiliBiliResponseBody.create());
        HttpResponse<String> response;
        try {
            // 此方法只在受限 Async 解析任务中调用，绝不在区域线程等待网络。
            // JDK 请求超时不能保证慢正文结束，必须对完整响应另设期限。
            response = pending.get(timeoutMillis, TimeUnit.MILLISECONDS);
        } finally {
            if (!pending.isDone()) pending.cancel(true);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new BiliBiliApiException(response.statusCode(), requestStage(URI.create(url).getPath()));
        }
        return response.body();
    }

    private void ensureActive() {
        if (closed.get() || Thread.currentThread().isInterrupted()) throw new CancellationException("provider is stopped");
    }

    private void warnFallback(String rawPath, Exception error) {
        long now = now();
        long warning = nextWarning.get();
        if (now >= warning && nextWarning.compareAndSet(warning, now + RETRY_MILLIS)) {
            LOGGER.warn("{} [{}; {}]", FALLBACK_MESSAGE,
                    VideoProviders.redactedSource(rawPath), failureSummary(error));
        }
    }

    @Override
    public synchronized void close() {
        if (!closed.compareAndSet(false, true)) return;
        apiSession.close();
        clients.keySet().forEach(HttpClient::shutdownNow);
        clients.clear();
        cache.invalidateAll();
        AVAILABLE_QUALITIES.invalidateAll();
        retryAfter.set(0L);
        nextWarning.set(0L);
    }

    private synchronized void cacheResult(String key, VideoCache value) {
        ensureActive();
        cache.put(key, value);
    }

    private static VideoInfo info(String playerName, String rawPath, VideoCache cached) {
        return new VideoInfo(playerName, cached.title, cached.url, rawPath, cached.url.isBlank() ? -1L : cached.expireTime,
                true, cached.params, cached.durationMs);
    }

    private static VideoInfo clientResolvableFallback(String playerName, String title, String rawPath, long durationMs) {
        String safeTitle = title == null || title.isBlank() ? rawPath : title;
        return new VideoInfo(playerName, safeTitle, "", rawPath, -1, true, NO_PARAMS, durationMs);
    }

    public static List<Integer> availableQualities(String rawPath) {
        String key = canonicalRawPath(rawPath);
        if (key == null) return List.of();
        List<Integer> qualities = AVAILABLE_QUALITIES.getIfPresent(key);
        return qualities == null ? List.of() : qualities;
    }

    public static boolean isBiliVideoRawPath(String rawPath) {
        return canonicalRawPath(rawPath) != null;
    }

    private ResolvedVideo resolvePlayUrl(HttpClient client, String bvid, String rawPath, VideoMeta meta, int qualityLimit) throws Exception {
        try {
            return resolveDash(client, bvid, rawPath, meta, qualityLimit);
        } catch (Exception dashError) {
            if (dashError instanceof InterruptedException || dashError instanceof CancellationException
                    || dashError instanceof BiliBiliApiException rejected && rejected.rateLimited()) throw dashError;
            try {
                return resolveProgressive(client, bvid, rawPath, meta, qualityLimit);
            } catch (Exception progressiveError) {
                progressiveError.addSuppressed(dashError);
                throw progressiveError;
            }
        }
    }

    private ResolvedVideo resolveProgressive(HttpClient client, String bvid, String rawPath, VideoMeta meta, int qualityLimit) throws Exception {
        String url = String.format(PLAY_URL, bvid, meta.cid(), qualityLimit, 0, 0, "html5");
        JsonObject data = playData(client, url);
        return progressiveVideo(data, rawPath);
    }

    private ResolvedVideo progressiveVideo(JsonObject data, String rawPath) {
        updateAvailableQualities(rawPath, data);
        JsonArray durl = data.getAsJsonArray("durl");
        if (durl == null || durl.isEmpty()) {
            throw new IllegalStateException("Bilibili progressive stream is unavailable");
        }
        JsonObject entry = durl.get(0).getAsJsonObject();
        String videoUrl = string(entry, "url");
        if (videoUrl.isBlank()) {
            throw new IllegalStateException("Bilibili progressive stream URL is missing");
        }
        return new ResolvedVideo(videoUrl, MPV_PARAMS);
    }

    private ResolvedVideo resolveDash(HttpClient client, String bvid, String rawPath, VideoMeta meta, int qualityLimit) throws Exception {
        int requestQuality = BiliQuality.providerLimit(BiliQuality.UNLIMITED);
        String url = String.format(PLAY_URL, bvid, meta.cid(), requestQuality, DASH_FNVAL, 1, "pc");
        JsonObject data = playData(client, url);
        return dashVideo(data, bvid, rawPath, qualityLimit);
    }

    private ResolvedVideo dashVideo(JsonObject data, String bvid, String rawPath, int qualityLimit) {
        updateAvailableQualities(rawPath, data);
        JsonObject dash = object(data, "dash");
        JsonArray videos = dash == null ? null : dash.getAsJsonArray("video");
        if (videos == null || videos.isEmpty()) {
            throw new IllegalStateException("Bilibili DASH stream is unavailable");
        }

        ArrayList<DashMedia> videoOptions = new ArrayList<>();
        Set<Integer> qualities = new HashSet<>();
        for (JsonElement element : videos) {
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            int id = intValue(item, "id", -1);
            String videoUrl = mediaUrl(item);
            if (id < 0 || videoUrl.isBlank()) continue;
            qualities.add(id);
            videoOptions.add(new DashMedia(videoUrl, id, intValue(item, "codecid", 0), intValue(item, "bandwidth", 0)));
        }
        if (videoOptions.isEmpty()) {
            throw new IllegalStateException("Bilibili DASH video URL is missing");
        }
        int selectedQuality = BiliQuality.bestAtOrBelow(qualities, qualityLimit);
        DashMedia video = videoOptions.stream()
                .filter(option -> option.quality == selectedQuality)
                .max(BiliBiliVideoProvider::compareVideoOption)
                .orElseGet(() -> videoOptions.stream()
                        .min((a, b) -> Integer.compare(BiliQuality.rank(a.quality), BiliQuality.rank(b.quality)))
                        .orElse(videoOptions.get(0)));

        String audioUrl = "";
        JsonArray audios = dash.getAsJsonArray("audio");
        if (audios != null && !audios.isEmpty()) {
            DashMedia audio = null;
            for (JsonElement element : audios) {
                if (!element.isJsonObject()) continue;
                JsonObject item = element.getAsJsonObject();
                String candidate = mediaUrl(item);
                if (candidate.isBlank()) continue;
                DashMedia media = new DashMedia(candidate, 0, 0, intValue(item, "bandwidth", 0));
                if (audio == null || media.bandwidth > audio.bandwidth) audio = media;
            }
            if (audio != null) audioUrl = audio.url;
        }
        return new ResolvedVideo(video.url, dashParams(audioUrl, bvid));
    }

    private JsonObject playData(HttpClient client, String url) throws Exception {
        String signed = apiSession.signedUrl(url, now());
        try {
            return requireData(fetch(client, signed), "playurl");
        } catch (BiliBiliApiException rejected) {
            if (!rejected.rateLimited() || !url.equals(signed)) throw rejected;
            try {
                prepareApiSession(client);
                return requireData(fetch(client, apiSession.signedUrl(url, now())), "signed-playurl");
            } catch (CancellationException | InterruptedException cancelled) {
                throw cancelled;
            } catch (Exception recoveryError) {
                rejected.addSuppressed(recoveryError);
                throw rejected;
            }
        }
    }

    private static JsonObject requireData(String body, String apiName) {
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        int code = root.has("code") ? root.get("code").getAsInt() : 0;
        if (code != 0) {
            throw new BiliBiliApiException(code, apiName);
        }
        JsonObject data = object(root, "data");
        if (data == null) throw new IllegalStateException("Bilibili " + apiName + " API returned no data");
        return data;
    }

    private synchronized void updateAvailableQualities(String rawPath, JsonObject data) {
        ensureActive();
        Set<Integer> qualities = new HashSet<>();
        JsonArray accept = data.getAsJsonArray("accept_quality");
        if (accept != null) {
            for (JsonElement element : accept) {
                if (element.isJsonPrimitive()) qualities.add(element.getAsInt());
            }
        }
        JsonArray supportFormats = data.getAsJsonArray("support_formats");
        if (supportFormats != null) {
            for (JsonElement element : supportFormats) {
                if (!element.isJsonObject()) continue;
                JsonObject format = element.getAsJsonObject();
                if (format.has("quality")) qualities.add(format.get("quality").getAsInt());
            }
        }
        if (!qualities.isEmpty()) {
            List<Integer> existing = AVAILABLE_QUALITIES.getIfPresent(rawPath);
            if (existing != null) qualities.addAll(existing);
            List<Integer> supported = BiliQuality.filterSupported(qualities);
            if (!supported.isEmpty()) AVAILABLE_QUALITIES.put(rawPath, supported);
        }
    }

    private static String[] dashParams(String audioUrl, String bvid) {
        String referer = "https://www.bilibili.com/video/" + bvid;
        if (audioUrl == null || audioUrl.isBlank()) {
            return new String[]{"user-agent=" + UA, "referrer=" + referer, VideoParams.PARAM_VIDEO_ONLY + "=true"};
        }
        return new String[]{
                "user-agent=" + UA,
                "referrer=" + referer,
                "audio-file=" + audioUrl,
                ":input-slave=" + audioUrl
        };
    }

    private static String canonicalRawPath(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) return null;
        Matcher matcher = REGEX.matcher(rawPath);
        if (!matcher.find()) return null;
        int page = matcher.group(2) != null ? Integer.parseInt(matcher.group(2)) : 1;
        return canonicalRawPath(matcher.group(1), page);
    }

    private static String canonicalRawPath(String bvid, int page) {
        return bvid + (page > 1 ? "?p=" + page : "");
    }

    private static JsonObject object(JsonObject object, String name) {
        if (object == null || !object.has(name)) return null;
        JsonElement element = object.get(name);
        return element == null || element.isJsonNull() || !element.isJsonObject() ? null : element.getAsJsonObject();
    }

    private static String mediaUrl(JsonObject object) {
        String value = string(object, "baseUrl");
        if (value.isBlank()) value = string(object, "base_url");
        if (!value.isBlank()) return value;
        JsonArray backups = object.has("backupUrl") ? object.getAsJsonArray("backupUrl") : object.getAsJsonArray("backup_url");
        if (backups == null || backups.isEmpty()) return "";
        JsonElement first = backups.get(0);
        return first == null || first.isJsonNull() ? "" : first.getAsString();
    }

    private static String string(JsonObject object, String name) {
        if (object == null || !object.has(name)) return "";
        JsonElement element = object.get(name);
        return element == null || element.isJsonNull() ? "" : element.getAsString();
    }

    private static int intValue(JsonObject object, String name, int fallback) {
        if (object == null || !object.has(name)) return fallback;
        JsonElement element = object.get(name);
        return element == null || element.isJsonNull() ? fallback : element.getAsInt();
    }

    private static int compareVideoOption(DashMedia a, DashMedia b) {
        int codec = Integer.compare(videoCodecRank(a), videoCodecRank(b));
        if (codec != 0) return codec;
        return Integer.compare(a.bandwidth, b.bandwidth);
    }

    private static int videoCodecRank(DashMedia media) {
        // Many hardware H.264 decoders do not handle Bilibili's 4K frame sizes; prefer HEVC for 4K+.
        return media.quality >= 120 && media.codecid == CODECID_HEVC ? 1 : 0;
    }

    private static String requestStage(String path) {
        if (path.contains("/wbi/view")) return "signed-view HTTP";
        if (path.contains("/wbi/playurl")) return "signed-playurl HTTP";
        if (path.endsWith("/view")) return "view HTTP";
        if (path.endsWith("/playurl")) return "playurl HTTP";
        if (path.endsWith("/nav")) return "nav HTTP";
        if (path.endsWith("/spi")) return "visitor HTTP";
        return "page HTTP";
    }

    private static String authenticationKey(String cookie) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cookie.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static String failureSummary(Exception error) {
        StringBuilder summary = new StringBuilder(error instanceof BiliBiliApiException ? error.getMessage() : error.getClass().getSimpleName());
        for (Throwable related : error.getSuppressed()) {
            if (related instanceof BiliBiliApiException) summary.append("; ").append(related.getMessage());
        }
        return summary.toString();
    }

    private record VideoCache(String title, String url, long expireTime, String[] params, long durationMs) {}

    private record ResolvedVideo(String url, String[] params) {}

    private record DashMedia(String url, int quality, int codecid, int bandwidth) {}
}
