package com.github.squi2rel.vp.provider;

import com.github.squi2rel.vp.i18n.VpTranslation;
import com.github.squi2rel.vp.video.VideoParams;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class KuGouMusicProvider implements IVideoProvider {
    private static final Pattern HASH = Pattern.compile("[a-fA-F0-9]{32}");

    public static String songHash(String link) {
        try {
            URI uri = URI.create(link);
            String host = uri.getHost();
            if (host == null || !host.matches("(?i)(?:www\\.|m\\.)?kugou\\.com") || uri.getRawUserInfo() != null
                    || uri.getPort() != -1 || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) return "";
            for (String part : (uri.getRawQuery() == null ? "" : uri.getRawQuery()).split("&")) {
                if (part.startsWith("hash=") && HASH.matcher(part.substring(5)).matches()) return part.substring(5).toLowerCase(Locale.ROOT);
            }
        } catch (IllegalArgumentException invalid) {
            return "";
        }
        return "";
    }

    public static String songLink(String hash) {
        return "https://www.kugou.com/yy/index.php?r=play/getdata&hash=" + hash;
    }

    public static CompletableFuture<Song> song(String hash) {
        if (!HASH.matcher(hash).matches()) return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid track hash"));
        var uri = URI.create("https://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=" + hash);
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Mozilla/5.0").header("Referer", "https://www.kugou.com/").build();
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
        var response = client.sendAsync(request, ignored -> new LimitedUtf8ResponseBody(256 * 1024));
        var result = response.thenApply(reply -> {
            if (reply.statusCode() != 200) throw new IllegalStateException("KuGou HTTP " + reply.statusCode());
            var data = JsonParser.parseString(reply.body()).getAsJsonObject();
            if (!"1".equals(value(data, "status"))) throw new IllegalStateException("Unavailable KuGou song");
            String path = value(data, "url");
            if (path.isBlank()) path = value(data, "play_url");
            if (path.startsWith("//")) path = "https:" + path;
            if (path.startsWith("http://")) path = "https://" + path.substring(7);
            String cover = value(data, "album_img");
            if (cover.isBlank()) cover = value(data, "imgUrl");
            return new Song(value(data, "songName"), value(data, "author_name"), path, duration(data), cover, value(data, "album_name"));
        });
        result.whenComplete((song, error) -> {
            if (result.isCancelled()) response.cancel(true);
            client.shutdown();
        });
        return result;
    }

    @Override
    public CompletableFuture<VideoInfo> from(String link, IProviderSource source) {
        String hash = songHash(link);
        if (hash.isEmpty()) return null;
        var lookup = song(hash);
        var result = lookup.handle((song, failure) -> {
            if (failure != null || !isPlayable(song.path())) {
                source.reply(VpTranslation.of("message.videoplayer.kugou_unavailable", "KuGou could not play this song"));
                return null;
            }
            return new VideoInfo(source.name(), song.title().isBlank() ? "KuGou" : song.title(), song.path(), songLink(hash),
                    System.currentTimeMillis() + Duration.ofMinutes(10).toMillis(), true, VideoParams.audioOnlyParams(), song.durationMs());
        });
        result.whenComplete((song, error) -> {
            if (result.isCancelled()) lookup.cancel(true);
        });
        return result;
    }

    private static boolean isPlayable(String path) {
        try {
            URI uri = URI.create(path);
            return "https".equals(uri.getScheme()) && uri.getRawUserInfo() == null && uri.getPort() == -1 && uri.getHost() != null
                    && uri.getHost().matches("(?i)[a-z0-9.-]+\\.(?:kugou\\.com|kgimg\\.com|kugoucdn\\.com)");
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static long duration(JsonObject data) {
        try {
            long seconds = Long.parseLong(value(data, "timeLength"));
            return seconds > 0 && seconds < 86400 ? seconds * 1000 : 0;
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    private static String value(JsonObject data, String key) {
        var field = data.get(key);
        return field != null && field.isJsonPrimitive() ? field.getAsString() : "";
    }

    public record Song(String title, String artist, String path, long durationMs, String cover, String album) {
        public Song(String title, String artist, String path, long durationMs, String cover) {
            this(title, artist, path, durationMs, cover, "");
        }
    }
}
