package com.github.squi2rel.vp.provider.bilibili;

import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class BiliCatalogClient {
    private static final String API = "https://api.bilibili.com";
    public static final int PAGE_SIZE = 16;
    private static final Pattern BVID = Pattern.compile("BV[0-9A-Za-z]{10}");
    private static final Pattern VIDEO_PATH = Pattern.compile("/video/(BV[0-9A-Za-z]{10}|av[1-9][0-9]{0,15})/?");
    private static final Pattern SEASON_PATH = Pattern.compile("/bangumi/play/(ss|ep)([1-9][0-9]{0,11})/?");
    private static final Pattern SHORT_PATH = Pattern.compile("/[A-Za-z0-9]{1,32}/?");
    private static final Pattern PAGE_PARAM = Pattern.compile("(?:^|&)p=([1-9][0-9]{0,5})(?:&|$)");
    private static final Pattern HIGHLIGHT = Pattern.compile("</?em(?:\\s[^>]*)?>", Pattern.CASE_INSENSITIVE);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    private BiliCatalogClient() {}

    public static Call<Page> fetch(String keyword, int page, boolean bangumi) {
        if (page == 1) {
            Lookup lookup = lookup(keyword);
            if (lookup != null) return exact(lookup);
            if (keyword.contains("://") || keyword.startsWith("www.")) {
                var failure = CompletableFuture.<Page>failedFuture(new IllegalArgumentException("Unsupported Bilibili link"));
                return new Call<>(failure, failure);
            }
        }
        boolean popular = !bangumi && keyword.isBlank();
        String path = popular
                ? "/x/web-interface/popular?ps=" + PAGE_SIZE + "&pn=" + page
                : "/x/web-interface/wbi/search/type?search_type=" + (bangumi ? "media_bangumi" : "video") + "&keyword="
                        + URLEncoder.encode(keyword, StandardCharsets.UTF_8) + "&page=" + page + "&page_size=" + PAGE_SIZE;
        var response = HTTP.sendAsync(request(URI.create(API + path), popular ? "www" : "search"),
                ignored -> BiliBiliResponseBody.create());
        return new Call<>(response, response.thenApply(reply -> parsePage(body(reply), popular, page, bangumi)));
    }

    public enum Feed { LIVE, POPULAR, RECOMMENDED, ANIMATION, FILM }

    public static Call<Page> feed(Feed feed, int page) {
        if (feed == Feed.POPULAR) return fetch("", page, false);
        if (feed == Feed.LIVE) return live("直播", page);
        String path = switch (feed) {
            case RECOMMENDED -> "/x/web-interface/index/top/feed/rcmd?ps=" + PAGE_SIZE + "&fresh_idx=" + page;
            case ANIMATION -> "/x/web-interface/ranking/v2?rid=1&type=all";
            case FILM -> "/x/web-interface/ranking/v2?rid=181&type=all";
            default -> throw new IllegalArgumentException("Unsupported feed");
        };
        var response = HTTP.sendAsync(request(URI.create(API + path), "www"), ignored -> BiliBiliResponseBody.create());
        var primary = new Call<>(response, response.thenApply(reply -> parseFeed(body(reply), feed, page)));
        if (feed == Feed.RECOMMENDED) return primary;
        // 分区榜单不可用时使用公开搜索，并明确标记为相关视频。翻页沿用同一来源。
        return primary.recover(() -> relatedFeed(feed, page));
    }

    public static Call<Page> relatedFeed(Feed feed, int page) {
        String topic = switch (feed) {
            case ANIMATION -> "动画";
            case FILM -> "影视";
            default -> throw new IllegalArgumentException("Unsupported category");
        };
        return fetch(topic, page, false).map(results -> new Page(results.videos(), List.of(),
                results.hasNext(), PageSource.RELATED));
    }

    private static Page parseFeed(String payload, Feed feed, int page) {
        boolean recommended = feed == Feed.RECOMMENDED;
        var result = data(payload, "data").getAsJsonArray(recommended ? "item" : "list");
        var all = new ArrayList<Video>();
        if (result != null) for (var entry : result) {
            if (!entry.isJsonObject()) continue;
            var item = entry.getAsJsonObject();
            String bvid = text(item, "bvid");
            String title = cleanTitle(text(item, "title"));
            if (!BVID.matcher(bvid).matches() || title.isBlank()) continue;
            var owner = item.get("owner");
            String author = owner != null && owner.isJsonObject() ? text(owner.getAsJsonObject(), "name") : "";
            String authorId = owner != null && owner.isJsonObject() ? text(owner.getAsJsonObject(), "mid") : "";
            all.add(new Video(bvid, title, author, duration(item, true), coverUri(text(item, "pic")), "", 1, "", "", authorId));
        }
        int start = recommended ? 0 : Math.min((page - 1) * PAGE_SIZE, all.size());
        int end = Math.min(start + PAGE_SIZE, all.size());
        return new Page(List.copyOf(all.subList(start, end)), recommended ? all.size() >= PAGE_SIZE / 2 : end < all.size());
    }

    public static Call<Page> live(String keyword, int page) {
        String path = "/x/web-interface/wbi/search/type?search_type=live_room&keyword="
                + URLEncoder.encode(keyword, StandardCharsets.UTF_8) + "&page=" + page + "&page_size=" + PAGE_SIZE;
        var response = HTTP.sendAsync(request(URI.create(API + path), "search"), ignored -> BiliBiliResponseBody.create());
        return new Call<>(response, response.thenApply(reply -> {
            JsonObject data = data(body(reply), "data");
            var result = data.getAsJsonArray("result");
            var videos = new ArrayList<Video>();
            if (result != null) for (var entry : result) {
                if (!entry.isJsonObject()) continue;
                var room = entry.getAsJsonObject();
                String id = text(room, "roomid");
                String title = cleanTitle(text(room, "title"));
                if (!id.matches("[1-9][0-9]{0,12}") || title.isBlank() || !"1".equals(text(room, "live_status"))) continue;
                String cover = text(room, "cover");
                if (cover.isBlank()) cover = text(room, "pic");
                videos.add(new Video(id, title, text(room, "uname"), "", coverUri(cover), "", 1, "", "https://live.bilibili.com/" + id, text(room, "uid")));
                if (videos.size() == PAGE_SIZE) break;
            }
            return new Page(List.copyOf(videos), data.has("numPages") && page < data.get("numPages").getAsInt());
        }));
    }

    public static boolean isVideoLookup(String input) {
        return lookup(input) != null;
    }

    public static Call<Page> fetchAuthors(String keyword, int page) {
        String path = "/x/web-interface/wbi/search/type?search_type=bili_user&keyword="
                + URLEncoder.encode(keyword, StandardCharsets.UTF_8) + "&page=" + page + "&page_size=" + PAGE_SIZE;
        var response = HTTP.sendAsync(request(URI.create(API + path), "search"), ignored -> BiliBiliResponseBody.create());
        return new Call<>(response, response.thenApply(reply -> parseAuthors(body(reply), page)));
    }

    public static Call<Page> authorVideos(Author author, int page) {
        if (author == null || !author.id().matches("[1-9][0-9]{0,18}") || page < 1) {
            var failed = CompletableFuture.<Page>failedFuture(new IllegalArgumentException("Invalid Bilibili author"));
            return new Call<>(failed, failed);
        }
        var full = authorUploads(author, page);
        // 后续页面失败时由菜单保留当前页，避免用首页的预览覆盖已加载的投稿。
        if (page != 1 || author.name() == null || author.name().isBlank()) return full;
        return full.recover(() -> authorSearchPreview(author));
    }

    private static Call<Page> authorSearchPreview(Author author) {
        // 投稿页不可用时先查作者公开展示的作品。没有精确 UID 匹配时再按视频结果核对。
        return fetchAuthors(author.name(), 1).map(page -> {
            var posts = page.authors().stream().filter(match -> author.id().equals(match.id()))
                    .flatMap(match -> match.posts().stream()).toList();
            if (posts.isEmpty()) throw new IllegalStateException("No public author posts");
            return authorPreview(author, posts);
        }).recover(() -> fetch(author.name(), 1, false).map(results -> authorPreview(author, results.videos()))
                .recover(() -> Call.completed(authorPreview(author, List.of()))));
    }

    static Page authorPreview(Author author, List<Video> matches) {
        var verified = new LinkedHashMap<String, Video>();
        for (var list : List.of(matches, author.posts())) {
            for (var video : list) {
                if (verified.size() == PAGE_SIZE) break;
                // 同名作者不可混排。只取作者 UID 完全匹配的稿件。
                if (author.id().equals(video.authorId()) && BVID.matcher(video.id()).matches()) {
                    verified.putIfAbsent(video.id(), video);
                }
            }
        }
        return new Page(List.copyOf(verified.values()), List.of(), false, PageSource.AUTHOR_PREVIEW);
    }

    private static Call<Page> authorUploads(Author author, int page) {
        var nav = HTTP.sendAsync(request(URI.create(API + "/x/web-interface/nav"), "www"),
                ignored -> BiliBiliResponseBody.create());
        var active = new java.util.concurrent.atomic.AtomicReference<CompletableFuture<?>>(nav);
        var result = nav.thenCompose(reply -> {
            JsonObject payload = JsonParser.parseString(body(reply)).getAsJsonObject();
            JsonObject data = payload.getAsJsonObject("data");
            JsonObject images = data == null ? null : data.getAsJsonObject("wbi_img");
            if (images == null) throw new IllegalStateException("Bilibili author signature is unavailable");
            String mixinKey = BiliWbiSignature.mixinKey(text(images, "img_url"), text(images, "sub_url"));
            Map<String, String> parameters = Map.of(
                    "mid", author.id(),
                    "pn", Integer.toString(page),
                    "ps", Integer.toString(PAGE_SIZE),
                    "order", "pubdate",
                    "tid", "0",
                    "keyword", "",
                    "platform", "web",
                    "web_location", "1550101"
            );
            URI uri = BiliWbiSignature.signedUri(API + "/x/space/wbi/arc/search", parameters,
                    mixinKey, System.currentTimeMillis() / 1000L);
            var response = HTTP.sendAsync(request(uri, "space"), ignored -> BiliBiliResponseBody.create());
            // 在查询作者信息和请求投稿列表之间切换页面时，一并取消后续请求。
            if (!active.compareAndSet(nav, response)) response.cancel(true);
            return response.thenApply(videoReply -> parseAuthorVideos(body(videoReply), author, page));
        });
        result.whenComplete((pageResult, error) -> {
            var running = active.getAndSet(null);
            if (result.isCancelled() && running != null) running.cancel(true);
        });
        return new Call<>(nav, result);
    }

    static Page parseAuthorVideos(String payload, Author author, int page) {
        JsonObject data = data(payload, "data");
        JsonObject list = data.getAsJsonObject("list");
        JsonArray values = list == null ? null : list.getAsJsonArray("vlist");
        var videos = new ArrayList<Video>();
        if (values != null) for (JsonElement entry : values) {
            if (videos.size() == PAGE_SIZE) break;
            if (!entry.isJsonObject()) continue;
            JsonObject item = entry.getAsJsonObject();
            String id = text(item, "bvid");
            String title = cleanTitle(text(item, "title"));
            if (!BVID.matcher(id).matches() || title.isBlank()) continue;
            videos.add(new Video(id, title, author.name(), duration(text(item, "length"), false),
                    coverUri(text(item, "pic")), "", 1, "", "", author.id()));
        }
        JsonObject pagination = data.getAsJsonObject("page");
        long count = 0L;
        if (pagination != null && pagination.has("count") && !pagination.get("count").isJsonNull()) {
            try {
                count = pagination.get("count").getAsLong();
            } catch (RuntimeException ignored) {
                count = 0L;
            }
        }
        return new Page(List.copyOf(videos), !videos.isEmpty() && (long) page * PAGE_SIZE < count);
    }

    static Page parseAuthors(String payload, int page) {
        JsonObject data = data(payload, "data");
        JsonElement result = data.get("result");
        var authors = new ArrayList<Author>();
        if (result != null && result.isJsonArray()) for (JsonElement item : result.getAsJsonArray()) {
            if (!item.isJsonObject()) continue;
            var user = item.getAsJsonObject();
            String id = text(user, "mid");
            String name = cleanTitle(text(user, "uname"));
            if (!id.matches("[1-9][0-9]{0,18}") || name.isBlank()) continue;
            String avatar = text(user, "upic");
            if (!avatar.contains("://") && !avatar.startsWith("//")) avatar = "https://" + avatar;
            authors.add(new Author(id, name, coverUri(avatar, "@128w_128h_1c.png"), parseAuthorPosts(user, name)));
            if (authors.size() == PAGE_SIZE) break;
        }
        boolean hasNext = data.has("numPages") && page < data.get("numPages").getAsInt();
        return new Page(List.of(), List.copyOf(authors), hasNext && !authors.isEmpty());
    }

    private static List<Video> parseAuthorPosts(JsonObject user, String author) {
        var posts = new ArrayList<Video>();
        JsonElement available = user.get("res");
        if (available != null && available.isJsonArray()) for (var entry : available.getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            var post = entry.getAsJsonObject();
            String bvid = text(post, "bvid");
            String title = cleanTitle(text(post, "title"));
            if (!BVID.matcher(bvid).matches() || title.isBlank()) continue;
            posts.add(new Video(bvid, title, author, duration(post, false), coverUri(text(post, "pic")),
                    "", 1, "", "", text(user, "mid")));
            if (posts.size() == PAGE_SIZE) break;
        }
        return List.copyOf(posts);
    }

    private static Call<Page> exact(Lookup lookup) {
        if (lookup.kind().equals("live")) {
            var response = HTTP.sendAsync(request(URI.create("https://api.live.bilibili.com/room/v1/Room/get_info?room_id=" + lookup.id()), "live"),
                    ignored -> BiliBiliResponseBody.create());
            return new Call<>(response, response.thenApply(reply -> {
                var room = data(body(reply), "data");
                var title = text(room, "title");
                if (title.isBlank() || !"1".equals(text(room, "live_status"))) return new Page(List.of(), false);
                return new Page(List.of(new Video(lookup.id(), title, "", "", coverUri(text(room, "user_cover")), "", 1, "",
                        "https://live.bilibili.com/" + lookup.id(), text(room, "uid"))), false);
            }));
        }
        // 跳转只读取 B 站短链的 Location，解析成功后仍向固定的 B 站 API 发请求。
        if (lookup.kind().equals("short")) {
            var response = HTTP.sendAsync(request(URI.create("https://b23.tv" + lookup.id()), "www"),
                    HttpResponse.BodyHandlers.discarding());
            var redirected = response.thenCompose(reply -> {
                Lookup target = lookup(reply.headers().firstValue("Location").orElse(""));
                if (target == null || target.kind().equals("short")) {
                    return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid Bilibili short link"));
                }
                return exact(target).result();
            });
            return new Call<>(response, redirected);
        }
        String path = switch (lookup.kind()) {
            case "bv" -> "/x/web-interface/view?bvid=" + lookup.id();
            case "av" -> "/x/web-interface/view?aid=" + lookup.id();
            case "ss" -> "/pgc/view/web/season?season_id=" + lookup.id();
            default -> "/pgc/view/web/season?ep_id=" + lookup.id();
        };
        var response = HTTP.sendAsync(request(URI.create(API + path), "www"), ignored -> BiliBiliResponseBody.create());
        return new Call<>(response, response.thenApply(reply -> parseExact(body(reply), lookup)));
    }

    static Lookup lookup(String input) {
        String value = input.strip();
        if (BVID.matcher(value).matches()) return new Lookup("bv", value, 1);
        if (value.matches("av[1-9][0-9]{0,15}")) return new Lookup("av", value.substring(2), 1);
        try {
            boolean domain = value.startsWith("www.bilibili.com/") || value.startsWith("bilibili.com/")
                    || value.startsWith("m.bilibili.com/") || value.startsWith("live.bilibili.com/") || value.startsWith("b23.tv/");
            URI uri = URI.create(domain ? "https://" + value : value);
            if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getPort() != -1
                    || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) return null;
            String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
            String path = uri.getPath();
            if (host.equals("b23.tv")) return SHORT_PATH.matcher(path).matches() ? new Lookup("short", path, 1) : null;
            if (host.equals("live.bilibili.com")) return path.matches("/[1-9][0-9]{0,12}/?")
                    ? new Lookup("live", path.substring(1).replace("/", ""), 1) : null;
            if (!List.of("www.bilibili.com", "bilibili.com", "m.bilibili.com").contains(host)) return null;
            var video = VIDEO_PATH.matcher(path);
            if (video.matches()) {
                String id = video.group(1);
                var page = PAGE_PARAM.matcher(uri.getRawQuery() == null ? "" : uri.getRawQuery());
                int part = page.find() ? Integer.parseInt(page.group(1)) : 1;
                return id.startsWith("BV") ? new Lookup("bv", id, part) : new Lookup("av", id.substring(2), part);
            }
            var season = SEASON_PATH.matcher(path);
            if (season.matches()) return new Lookup(season.group(1), season.group(2), 1);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
        return null;
    }

    private static Page parseExact(String response, Lookup lookup) {
        boolean season = lookup.kind().equals("ss") || lookup.kind().equals("ep");
        JsonObject data = data(response, season ? "result" : "data");
        String title = text(data, "title");
        String id = text(data, "bvid");
        String seasonId = season ? text(data, "season_id") : "";
        if (title.isBlank() || (season ? !seasonId.matches("[1-9][0-9]{0,11}") : !BVID.matcher(id).matches())) {
            return new Page(List.of(), false);
        }
        var owner = data.get("owner");
        String author = owner != null && owner.isJsonObject() ? text(owner.getAsJsonObject(), "name") : "";
        String authorId = owner != null && owner.isJsonObject() ? text(owner.getAsJsonObject(), "mid") : "";
        return new Page(List.of(new Video(id, title, author, duration(data, true),
                coverUri(text(data, season ? "cover" : "pic")), seasonId, lookup.part(),
                lookup.kind().equals("ep") ? lookup.id() : "", "", authorId)), false);
    }

    public static Call<List<Episode>> episodes(Video video) {
        boolean bangumi = !video.season().isEmpty();
        String path = bangumi ? "/pgc/view/web/season?season_id=" + video.season() : "/x/web-interface/view?bvid=" + video.id();
        var response = HTTP.sendAsync(request(URI.create(API + path), "www"), ignored -> BiliBiliResponseBody.create());
        return new Call<>(response, response.thenApply(reply -> parseEpisodes(body(reply), video, bangumi)));
    }

    public static Call<byte[]> cover(URI image) {
        var response = HTTP.sendAsync(request(image, "www"),
                ignored -> HttpResponse.BodySubscribers.limiting(HttpResponse.BodySubscribers.ofByteArray(), 4 * 1024 * 1024));
        return new Call<>(response, response.thenApply(BiliCatalogClient::body));
    }

    private static HttpRequest request(URI uri, String referer) {
        return HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10))
                .header("User-Agent", BiliBiliProvider.UA)
                .header("Referer", "https://" + referer + ".bilibili.com/").build();
    }

    private static <T> T body(HttpResponse<T> response) {
        if (response.statusCode() != 200) throw new IllegalStateException("Bilibili catalog HTTP " + response.statusCode());
        return response.body();
    }

    static Page parsePage(String body, boolean popular, int page, boolean bangumi) {
        JsonObject data = data(body, "data");
        JsonElement list = data.get(popular ? "list" : "result");
        List<Video> videos = new ArrayList<>();
        if (list != null && list.isJsonArray()) for (JsonElement entry : list.getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            JsonObject item = entry.getAsJsonObject();
            String id = text(item, "bvid");
            String season = bangumi ? text(item, "season_id") : "";
            String title = cleanTitle(text(item, "title"));
            if (title.isBlank() || (bangumi ? !season.matches("[1-9][0-9]{0,11}") : !BVID.matcher(id).matches())) continue;
            JsonElement owner = item.get("owner");
            String author = popular && owner != null && owner.isJsonObject()
                    ? text(owner.getAsJsonObject(), "name") : text(item, "author");
            String authorId = owner != null && owner.isJsonObject()
                    ? text(owner.getAsJsonObject(), "mid") : text(item, "mid");
            if (authorId.isBlank()) authorId = text(item, "author_mid");
            videos.add(new Video(id, title, author, duration(item, popular), coverUri(text(item, bangumi ? "cover" : "pic")),
                    season, 1, "", "", authorId));
            if (videos.size() == PAGE_SIZE) break;
        }
        boolean hasNext = popular ? data.has("no_more") && !data.get("no_more").getAsBoolean() && !videos.isEmpty()
                : data.has("numPages") && page < data.get("numPages").getAsInt();
        return new Page(List.copyOf(videos), hasNext);
    }

    static List<Episode> parseEpisodes(String body, Video video, boolean bangumi) {
        JsonElement values = data(body, bangumi ? "result" : "data").get(bangumi ? "episodes" : "pages");
        if (values == null || !values.isJsonArray()) return List.of();
        var episodes = new ArrayList<Episode>();
        for (JsonElement element : values.getAsJsonArray()) {
            if (!element.isJsonObject()) continue;
            var value = element.getAsJsonObject();
            String number = text(value, bangumi ? "title" : "page");
            String name = text(value, bangumi ? "long_title" : "part");
            String url;
            if (bangumi) {
                String id = text(value, "bvid");
                if (!BVID.matcher(id).matches()) continue;
                url = "https://www.bilibili.com/video/" + id;
            } else {
                if (!number.matches("[1-9][0-9]{0,5}")) continue;
                url = video.url(Integer.parseInt(number));
            }
            episodes.add(new Episode(number, name, url, bangumi ? text(value, "id") : number));
            if (episodes.size() == 500) break;
        }
        return List.copyOf(episodes);
    }

    private static JsonObject data(String body, String field) {
        JsonObject response = JsonParser.parseString(body).getAsJsonObject();
        if (response.get("code").getAsInt() != 0) throw new IllegalStateException("Bilibili catalog API " + response.get("code").getAsInt());
        return response.getAsJsonObject(field);
    }

    private static String cleanTitle(String title) {
        return HIGHLIGHT.matcher(title).replaceAll("").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }

    private static URI coverUri(String value) {
        return coverUri(value, "@360w_202h_1c.png");
    }

    private static URI coverUri(String value, String size) {
        try {
            URI uri = URI.create(value.startsWith("//") ? "https:" + value : value);
            String path = uri.getPath();
            if (uri.getHost() == null || !uri.getHost().matches("i[0-9]+\\.hdslb\\.com")
                    || path == null || !path.matches("/bfs/[A-Za-z0-9_./-]+\\.(jpg|jpeg|png|webp)")) return null;
            return URI.create("https://" + uri.getHost() + path + size);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static String text(JsonObject item, String key) {
        JsonElement value = item.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static String duration(JsonObject item, boolean popular) {
        return duration(text(item, "duration"), popular);
    }

    private static String duration(String value, boolean popular) {
        try {
            long seconds;
            if (popular) {
                seconds = Long.parseLong(value);
            } else {
                String[] parts = value.split(":");
                if (parts.length < 2 || parts.length > 3) return "";
                seconds = 0;
                for (String part : parts) {
                    if (!part.matches("[0-9]{1,6}")) return "";
                    seconds = seconds * 60 + Long.parseLong(part);
                }
            }
            if (seconds <= 0 || seconds > 359999) return "";
            return seconds >= 3600
                    ? String.format(java.util.Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                    : String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
        } catch (NumberFormatException invalid) {
            return "";
        }
    }

    record Lookup(String kind, String id, int part) {}

    public record Video(String id, String title, String author, String duration, URI cover, String season,
                        int part, String episodeId, String source, String authorId, String album) {
        public Video(String id, String title, String author, String duration, URI cover, String season,
                     int part, String episodeId, String source, String authorId) {
            this(id, title, author, duration, cover, season, part, episodeId, source, authorId, "");
        }

        public Video {
            album = album == null ? "" : album;
            source = source == null ? "" : source;
            authorId = authorId != null && authorId.matches("[1-9][0-9]{0,18}") ? authorId : "";
        }

        public Video(String id, String title, String author, String duration, URI cover, String season,
                     int part, String episodeId, String source) {
            this(id, title, author, duration, cover, season, part, episodeId, source, "");
        }

        public Video(String id, String title, String author, String duration, URI cover, String season, int part, String episodeId) {
            this(id, title, author, duration, cover, season, part, episodeId, "", "");
        }

        public boolean supportsEpisodeLookup() {
            return source.isEmpty();
        }

        public String url() {
            return source.isEmpty() ? url(part) : source;
        }

        private String url(int index) {
            String base = "https://www.bilibili.com/video/" + id;
            return index > 1 ? base + "?p=" + index : base;
        }
    }

    public record Episode(String number, String title, String url, String id) {}

    public record Author(String id, String name, URI avatar, List<Video> posts) {}

    public enum PageSource { STANDARD, RELATED, AUTHOR_PREVIEW }

    public record Page(List<Video> videos, List<Author> authors, boolean hasNext, PageSource source) {
        public Page(List<Video> videos, List<Author> authors, boolean hasNext) {
            this(videos, authors, hasNext, PageSource.STANDARD);
        }

        public Page(List<Video> videos, boolean hasNext) {
            this(videos, List.of(), hasNext);
        }
    }

    public record Call<T>(CompletableFuture<?> response, CompletableFuture<T> result) {
        public static <T> Call<T> completed(T value) {
            var done = CompletableFuture.completedFuture(value);
            return new Call<>(done, done);
        }

        public <U> Call<U> map(Function<T, U> transform) {
            return then(value -> completed(transform.apply(value)));
        }

        public <U> Call<U> then(Function<T, Call<U>> next) {
            return chain((value, error) -> {
                if (error != null) throw new java.util.concurrent.CompletionException(error);
                return next.apply(value);
            });
        }

        public Call<T> recover(Supplier<Call<T>> fallback) {
            return chain((value, error) -> error == null ? completed(value) : fallback.get());
        }

        // 取消操作传播到正在运行的请求。切页后不再发起补图或备用目录请求。
        private <U> Call<U> chain(BiFunction<T, Throwable, Call<U>> next) {
            var active = new AtomicReference<Call<?>>(this);
            var output = new CompletableFuture<U>();
            output.whenComplete((value, error) -> {
                var running = active.getAndSet(null);
                if (output.isCancelled() && running != null) running.cancel();
            });
            result.whenComplete((value, error) -> {
                if (output.isDone() || result.isCancelled()) {
                    output.cancel(false);
                    return;
                }
                try {
                    Call<U> following = next.apply(value, error);
                    if (!active.compareAndSet(this, following)) {
                        following.cancel();
                        return;
                    }
                    following.result().whenComplete((answer, failure) -> {
                        if (failure != null) output.completeExceptionally(failure);
                        else output.complete(answer);
                    });
                } catch (RuntimeException failure) {
                    output.completeExceptionally(failure);
                }
            });
            return new Call<>(response, output);
        }

        public void cancel() {
            result.cancel(false);
            response.cancel(true);
        }
    }
}
