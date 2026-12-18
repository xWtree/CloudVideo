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
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class CloudMusicCatalog {
    private static final int PAGE_SIZE = 7;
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
        if (query.isBlank()) return chart(kugou);
        String hash = KuGouMusicProvider.songHash(query);
        if (!hash.isEmpty()) {
            var song = KuGouMusicProvider.song(hash);
            return new Call<>(song, song.thenApply(item -> new Page(List.of(track(hash, item.title(), item.artist(),
                    item.durationMs(), KuGouMusicProvider.songLink(hash))), false)));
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
        return new Call<>(response, response.thenApply(json -> songs(json, kugou, false, page)));
    }

    private static Call<Page> chart(boolean kuGou) {
        String url = kuGou ? "https://m.kugou.com/rank/info/8888?json=true"
                : "https://music.163.com/api/playlist/detail?id=3778678";
        var response = request(url, kuGou);
        return new Call<>(response, response.thenApply(json -> {
            JsonObject payload = json.getAsJsonObject(kuGou ? "songs" : "result");
            if (payload == null) throw new IllegalStateException("Music chart unavailable");
            var entries = payload.getAsJsonArray(kuGou ? "list" : "tracks");
            return new Page(tracks(entries, kuGou, true), false);
        }));
    }

    private static CompletableFuture<JsonObject> request(String url, boolean kugou) {
        var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).header("User-Agent", "Mozilla/5.0")
                .header("Referer", kugou ? "https://www.kugou.com/" : "https://music.163.com/").build();
        return HTTP.sendAsync(request, ignored -> HttpResponse.BodySubscribers.limiting(HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8), 2 * 1024 * 1024))
                .thenApply(reply -> {
                    if (reply.statusCode() != 200) throw new IllegalStateException("Music catalog HTTP " + reply.statusCode());
                    return JsonParser.parseString(reply.body()).getAsJsonObject();
                });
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
            long millis = number(song, kuGou && !chart ? "Duration" : "duration") * (kuGou ? 1000 : 1);
            String link = kuGou ? KuGouMusicProvider.songLink(id) : "https://music.163.com/song?id=" + id;
            videos.add(track(id, title, artist, millis, link));
            if (videos.size() == PAGE_SIZE) break;
        }
        return List.copyOf(videos);
    }

    private static Video track(String id, String title, String artist, long millis, String link) {
        long seconds = millis / 1000;
        String duration = seconds > 0 ? String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60) : "";
        return new Video(id, title, artist, duration, null, "", 1, "", link);
    }

    private static String artists(JsonObject song, boolean kuGou) {
        var names = new ArrayList<String>();
        JsonArray artists = song.getAsJsonArray(kuGou ? "authors" : "artists");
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
