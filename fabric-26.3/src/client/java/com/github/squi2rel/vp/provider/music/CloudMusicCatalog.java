package com.github.squi2rel.vp.provider.music;

import com.github.squi2rel.vp.provider.CloudMusicProvider;
import com.github.squi2rel.vp.provider.KuGouMusicProvider;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Call;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Page;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Video;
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
import java.util.HashMap;
import java.util.stream.Collectors;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class CloudMusicCatalog {
    private static final int PAGE_SIZE = 7;
    private static final int KUGOU_BATCH_SIZE = 30;
    private static final int CHART_LIMIT = 500;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    private CloudMusicCatalog() {}

    public static boolean isMusicLink(String value) {
        return isNetEaseLink(value) || isKuGouLink(value);
    }

    public static boolean isNetEaseLink(String value) {
        return CloudMusicProvider.REGEX.matcher(value).find();
    }

    public static boolean isKuGouLink(String value) {
        return !KuGouMusicProvider.songHash(value).isEmpty();
    }

    public static Call<Page> fetch(String query, int page, boolean kugou) {
        if (query.isBlank()) return chart(kugou, page);
        String hash = KuGouMusicProvider.songHash(query);
        if (!hash.isEmpty()) {
            var song = KuGouMusicProvider.song(hash);
            return new Call<>(song, song.thenApply(item -> new Page(List.of(track(hash, item.title(), item.artist(),
                    item.durationMs(), KuGouMusicProvider.songLink(hash), coverUri(item.cover()), item.album())), false)));
        }
        var song = CloudMusicProvider.REGEX.matcher(query);
        if (song.find()) {
            String id = song.group(1);
            var response = request("https://music.163.com/api/song/detail?ids=%5B" + id + "%5D", false);
            return new Call<>(response, response.thenApply(json -> songs(json, false, true, 1)));
        }
        if (query.contains("://")) {
            var result = CompletableFuture.<Page>failedFuture(new IllegalArgumentException("Unsupported music link"));
            return new Call<>(result, result);
        }
        String key = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String url = kugou ? "https://songsearch.kugou.com/song_search_v2?pagesize=" + PAGE_SIZE + "&page=" + page + "&keyword=" + key
                : "https://music.163.com/api/search/get/web?type=1&limit=" + PAGE_SIZE + "&offset=" + ((page - 1) * PAGE_SIZE) + "&s=" + key;
        var response = request(url, kugou);
        var search = new Call<>(response, response.thenApply(json -> songs(json, kugou, false, page)));
        return kugou ? search : search.then(CloudMusicCatalog::completeAlbumCovers);
    }

    // 网易云搜索常只给出 picId。按当前页的曲目 ID 批量补齐封面，保留原始排序和翻页状态。
    private static Call<Page> completeAlbumCovers(Page page) {
        String ids = page.videos().stream().filter(song -> song.cover() == null)
                .map(Video::id).distinct().limit(PAGE_SIZE).collect(Collectors.joining(","));
        if (ids.isEmpty()) return Call.completed(page);
        String query = URLEncoder.encode("[" + ids + "]", StandardCharsets.UTF_8);
        var details = request("https://music.163.com/api/song/detail?ids=" + query, false, 3);
        var enriched = details.thenApply(json -> mergeAlbumCovers(page, songs(json, false, true, 1)));
        return new Call<>(details, enriched).recover(() -> Call.completed(page));
    }

    static Page mergeAlbumCovers(Page page, Page details) {
        var albums = new HashMap<String, Video>();
        for (var song : details.videos()) {
            if (song.cover() != null) albums.put(song.id(), song);
        }
        if (albums.isEmpty()) return page;
        var tracks = new ArrayList<Video>(page.videos().size());
        for (var song : page.videos()) {
            var detail = albums.get(song.id());
            if (song.cover() != null || detail == null) {
                tracks.add(song);
                continue;
            }
            tracks.add(new Video(song.id(), song.title(), song.author(), song.duration(), detail.cover(),
                    song.season(), song.part(), song.episodeId(), song.source(), song.authorId(),
                    song.album().isBlank() ? detail.album() : song.album()));
        }
        return new Page(List.copyOf(tracks), page.hasNext());
    }

    private static Call<Page> chart(boolean kuGou, int page) {
        if (kuGou) return kuGouChart(page);
        var response = request("https://music.163.com/api/playlist/detail?id=3778678", false);
        return new Call<>(response, response.thenApply(json -> {
            var payload = json.getAsJsonObject("result");
            if (payload == null) throw new IllegalStateException("Music chart unavailable");
            List<Video> items = tracks(payload.getAsJsonArray("tracks"), false, true);
            int first = Math.clamp((long) (page - 1) * PAGE_SIZE, 0, items.size());
            int end = Math.min(items.size(), first + PAGE_SIZE);
            return new Page(List.copyOf(items.subList(first, end)), end < items.size());
        }));
    }

    // 酷狗固定每批返回 30 首。菜单每页 7 首，跨批时只合并所需的两段。
    private static Call<Page> kuGouChart(int page) {
        long start = (long) (page - 1) * PAGE_SIZE;
        if (start < 0 || start >= CHART_LIMIT) {
            var empty = CompletableFuture.completedFuture(new Page(List.of(), false));
            return new Call<>(empty, empty);
        }
        int first = (int) start;
        int batch = first / KUGOU_BATCH_SIZE + 1;
        int offset = first % KUGOU_BATCH_SIZE;
        var current = chartBatch(batch);
        var following = offset + PAGE_SIZE > KUGOU_BATCH_SIZE && batch * KUGOU_BATCH_SIZE < CHART_LIMIT
                ? chartBatch(batch + 1) : CompletableFuture.<JsonObject>completedFuture(null);
        var result = current.thenCombine(following, (left, right) -> {
            var payload = left.getAsJsonObject("songs");
            if (payload == null) throw new IllegalStateException("Music chart unavailable");
            int total = Math.clamp(number(payload, "total"), 0, CHART_LIMIT);
            var slice = new JsonArray();
            appendChartRows(slice, payload.getAsJsonArray("list"), offset);
            if (right != null && right.has("songs")) {
                appendChartRows(slice, right.getAsJsonObject("songs").getAsJsonArray("list"), 0);
            }
            return new Page(tracks(slice, true, true), first + PAGE_SIZE < total);
        });
        result.whenComplete((value, error) -> {
            if (result.isCancelled()) {
                current.cancel(true);
                following.cancel(true);
            }
        });
        return new Call<>(current, result);
    }

    private static CompletableFuture<JsonObject> chartBatch(int batch) {
        return request("https://m.kugou.com/rank/info/8888?json=true&page=" + batch, true);
    }

    private static void appendChartRows(JsonArray target, JsonArray source, int first) {
        if (source == null) return;
        for (int i = first; i < source.size() && target.size() < PAGE_SIZE; i++) target.add(source.get(i));
    }

    private static CompletableFuture<JsonObject> request(String url, boolean kugou) {
        return request(url, kugou, 10);
    }

    private static CompletableFuture<JsonObject> request(String url, boolean kugou, int timeoutSeconds) {
        var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(timeoutSeconds)).header("User-Agent", "Mozilla/5.0")
                .header("Referer", kugou ? "https://www.kugou.com/" : "https://music.163.com/").build();
        var response = HTTP.sendAsync(request, ignored -> HttpResponse.BodySubscribers.limiting(
                HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8), 2 * 1024 * 1024));
        var decoded = response.thenApply(reply -> {
            if (reply.statusCode() != 200) throw new IllegalStateException("Music catalog HTTP " + reply.statusCode());
            return JsonParser.parseString(reply.body()).getAsJsonObject();
        });
        decoded.whenComplete((value, error) -> {
            if (decoded.isCancelled()) response.cancel(true);
        });
        return decoded;
    }

    private static Page songs(JsonObject json, boolean kuGou, boolean exact, int page) {
        if (!(kuGou ? "1".equals(value(json, "status")) : "200".equals(value(json, "code")))) {
            throw new IllegalStateException("Music search unavailable");
        }
        JsonObject payload = exact ? json : json.getAsJsonObject(kuGou ? "data" : "result");
        if (payload == null) return new Page(List.of(), false);
        return new Page(tracks(payload.getAsJsonArray(kuGou ? "lists" : "songs"), kuGou, false),
                !exact && number(payload, kuGou ? "total" : "songCount") > (long) page * PAGE_SIZE);
    }

    private static List<Video> tracks(JsonArray entries, boolean kuGou, boolean chart) {
        if (entries == null) return List.of();
        var videos = new ArrayList<Video>(PAGE_SIZE);
        for (var entry : entries) {
            if (!entry.isJsonObject()) continue;
            var song = entry.getAsJsonObject();
            String id = value(song, kuGou ? chart ? "hash" : "FileHash" : "id");
            String title = value(song, kuGou ? chart ? "songname" : "SongName" : "name");
            if (title.isBlank() || !id.matches(kuGou ? "[a-fA-F0-9]{32}" : "[1-9][0-9]{0,18}")) continue;
            String artist = kuGou && !chart ? value(song, "SingerName") : artists(song, kuGou);
            if (artist.isBlank() && kuGou) artist = value(song, "singername");
            long millis = number(song, kuGou && !chart ? "Duration" : "duration") * (kuGou ? 1000 : 1);
            if (!kuGou && millis <= 0) millis = number(song, "dt");
            String link = kuGou ? KuGouMusicProvider.songLink(id) : "https://music.163.com/song?id=" + id;
            URI cover = kuGou ? coverUri(value(song, "album_sizable_cover")) : albumCover(song);
            if (kuGou && cover == null) cover = coverUri(value(song, "AlbumImage"));
            if (kuGou && cover == null) cover = coverUri(value(song, "Image"));
            if (kuGou && cover == null) cover = coverUri(value(song, "imgurl"));
            var album = song.get("album");
            if (album == null || !album.isJsonObject()) album = song.get("al");
            String albumName = kuGou ? value(song, chart ? "album_name" : "AlbumName")
                    : album != null && album.isJsonObject() ? value(album.getAsJsonObject(), "name") : "";
            videos.add(track(id, title, artist, millis, link, cover, albumName));
            if (videos.size() == (chart && !kuGou ? CHART_LIMIT : PAGE_SIZE)) break;
        }
        return List.copyOf(videos);
    }

    private static Video track(String id, String title, String artist, long millis, String link, URI cover, String album) {
        long seconds = millis / 1000;
        String duration = seconds > 0 ? String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60) : "";
        return new Video(id, title, artist, duration, cover, "", 1, "", link, "", album);
    }

    private static URI albumCover(JsonObject song) {
        var album = song.get("album");
        if (album == null || !album.isJsonObject()) album = song.get("al");
        if (album == null || !album.isJsonObject()) return null;
        String url = value(album.getAsJsonObject(), "picUrl");
        if (url.isBlank()) url = value(album.getAsJsonObject(), "blurPicUrl");
        return coverUri(url);
    }

    private static URI coverUri(String url) {
        if (url.isBlank()) return null;
        try {
            String resolved = url.replace("{size}", "150");
            if (resolved.startsWith("//")) resolved = "https:" + resolved;
            if (resolved.startsWith("http://")) resolved = "https://" + resolved.substring(7);
            URI uri = URI.create(resolved);
            if (isNetEaseCover(uri) && uri.getRawQuery() == null) uri = URI.create(resolved + "?param=160y160");
            return isMusicCover(uri) ? uri : null;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static boolean isNetEaseCover(URI uri) {
        return uri.getHost() != null && uri.getHost().matches("p[0-9]+\\.music\\.126\\.net");
    }

    public static URI worldCover(URI uri) {
        if (uri == null || !isMusicCover(uri)) return uri;
        if (isNetEaseCover(uri) && "param=160y160".equals(uri.getRawQuery())) {
            String address = uri.toString();
            return URI.create(address.substring(0, address.indexOf('?')) + "?param=1280y1280");
        }
        return uri;
    }

    public static boolean isMusicCover(URI uri) {
        if (!"https".equals(uri.getScheme()) || uri.getRawUserInfo() != null || uri.getPort() != -1
                || uri.getHost() == null || uri.getFragment() != null) return false;
        return isNetEaseCover(uri) || uri.getHost().equals("imge.kugou.com") || uri.getHost().equals("singerimg.kugou.com");
    }

    public static Call<byte[]> cover(URI uri) {
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).header("User-Agent", "Mozilla/5.0")
                .header("Referer", isNetEaseCover(uri) ? "https://music.163.com/" : "https://www.kugou.com/").build();
        var response = HTTP.sendAsync(request, ignored -> HttpResponse.BodySubscribers.limiting(
                HttpResponse.BodySubscribers.ofByteArray(), 3 * 1024 * 1024));
        return new Call<>(response, response.thenApply(reply -> {
            if (reply.statusCode() != 200) throw new IllegalStateException("Music cover HTTP " + reply.statusCode());
            return reply.body();
        }));
    }

    public static String trackKey(String url) {
        String hash = KuGouMusicProvider.songHash(url);
        if (!hash.isEmpty()) return "kugou:" + hash;
        var netease = CloudMusicProvider.REGEX.matcher(url);
        return netease.find() ? "netease:" + netease.group(1) : url;
    }

    private static String artists(JsonObject song, boolean kuGou) {
        var names = new ArrayList<String>();
        var field = song.get(kuGou ? "authors" : "artists");
        if (!kuGou && (field == null || !field.isJsonArray())) field = song.get("ar");
        JsonArray artists = field != null && field.isJsonArray() ? field.getAsJsonArray() : null;
        if (artists != null) for (var artist : artists) {
            if (!artist.isJsonObject()) continue;
            String name = value(artist.getAsJsonObject(), kuGou ? "author_name" : "name");
            if (!name.isBlank()) names.add(name);
        }
        return String.join(" / ", names);
    }

    private static long number(JsonObject object, String key) {
        try {
            return Long.parseLong(value(object, key));
        } catch (NumberFormatException invalid) {
            return 0L;
        }
    }

    private static String value(JsonObject object, String key) {
        var value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
