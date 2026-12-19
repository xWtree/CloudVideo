package com.github.squi2rel.vp.provider.music;

import com.github.squi2rel.vp.provider.CloudMusicProvider;
import com.github.squi2rel.vp.provider.KuGouMusicProvider;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class MusicLyrics {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_LINES = 1024;
    private static final Pattern TIME = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]");
    private static final Pattern OFFSET = Pattern.compile("(?im)^\\s*\\[offset:([+-]?\\d{1,8})]\\s*$");

    private MusicLyrics() {}

    public static CompletableFuture<List<Line>> fetch(String url) {
        var result = new CompletableFuture<List<Line>>();
        var netease = CloudMusicProvider.REGEX.matcher(url);
        String hash = KuGouMusicProvider.songHash(url);
        if (netease.find()) {
            request(result, "https://music.163.com/api/song/lyric?lv=1&id=" + netease.group(1), false)
                    .thenApply(json -> {
                        if ("true".equals(value(json, "nolyric"))) return List.of(new Line(0, "纯音乐，无歌词"));
                        var lrc = json.get("lrc");
                        return parse(lrc != null && lrc.isJsonObject() ? value(lrc.getAsJsonObject(), "lyric") : "");
                    })
                    .whenComplete((lines, error) -> finish(result, lines, error));
        } else if (!hash.isEmpty()) {
            request(result, "https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&hash=" + hash, true)
                    .thenCompose(json -> {
                        var candidates = json.getAsJsonArray("candidates");
                        if (candidates == null || candidates.isEmpty() || result.isCancelled()) return CompletableFuture.completedFuture(List.<Line>of());
                        var first = candidates.get(0).getAsJsonObject();
                        String id = value(first, "id");
                        String access = value(first, "accesskey");
                        if (!id.matches("[0-9]{1,20}") || !access.matches("[a-zA-Z0-9_-]{1,128}")) return CompletableFuture.completedFuture(List.<Line>of());
                        return request(result, "https://lyrics.kugou.com/download?ver=1&client=pc&fmt=lrc&charset=utf8&id="
                                + id + "&accesskey=" + access, true)
                                .thenApply(body -> parse(new String(Base64.getMimeDecoder().decode(value(body, "content")), StandardCharsets.UTF_8)));
                    }).whenComplete((lines, error) -> finish(result, lines, error));
        } else {
            result.complete(List.of());
        }
        return result;
    }

    private static CompletableFuture<JsonObject> request(CompletableFuture<?> owner, String url, boolean kugou) {
        var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("User-Agent", "Mozilla/5.0")
                .header("Referer", kugou ? "https://www.kugou.com/" : "https://music.163.com/").build();
        var response = HTTP.sendAsync(request, ignored -> HttpResponse.BodySubscribers.limiting(
                HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8), MAX_BYTES));
        owner.whenComplete((data, error) -> {
            if (owner.isCancelled()) response.cancel(true);
        });
        return response.thenApply(reply -> {
            if (reply.statusCode() != 200) throw new IllegalStateException("Lyrics HTTP " + reply.statusCode());
            return JsonParser.parseString(reply.body()).getAsJsonObject();
        });
    }

    private static void finish(CompletableFuture<List<Line>> result, List<Line> lines, Throwable error) {
        result.complete(error == null ? lines : List.of());
    }

    private static String value(JsonObject json, String key) {
        var element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : "";
    }

    public static List<Line> parse(String lrc) {
        var offsets = OFFSET.matcher(lrc);
        long offset = offsets.find() ? Long.parseLong(offsets.group(1)) : 0;
        var sorted = new TreeMap<Long, String>();
        for (String raw : lrc.split("\\R")) {
            String line = raw.replace("\uFEFF", "").stripLeading();
            var stamps = TIME.matcher(line);
            int end = 0;
            while (stamps.find() && stamps.start() == end) end = stamps.end();
            if (end == 0) continue;
            String content = line.substring(end).strip();
            if (content.length() > 256) content = content.substring(0, content.offsetByCodePoints(0, Math.min(200, content.codePointCount(0, content.length()))));
            stamps.reset();
            while (stamps.find() && stamps.end() <= end) {
                int seconds = Integer.parseInt(stamps.group(2));
                if (seconds >= 60) continue;
                String fraction = stamps.group(3);
                long ms = fraction == null ? 0 : Integer.parseInt((fraction + "00").substring(0, 3));
                long time = Math.max(0, (Long.parseLong(stamps.group(1)) * 60 + seconds) * 1000 + ms + offset);
                if (!content.isEmpty() || !sorted.containsKey(time)) sorted.put(time, content);
                if (sorted.size() >= MAX_LINES) break;
            }
            if (sorted.size() >= MAX_LINES) break;
        }
        if (sorted.values().stream().allMatch(String::isEmpty)) return List.of();
        return sorted.entrySet().stream().map(entry -> new Line(entry.getKey(), entry.getValue())).toList();
    }

    public static int currentIndex(List<Line> lines, long progress) {
        int low = 0, high = lines.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (lines.get(middle).timeMs() <= progress) low = middle + 1;
            else high = middle;
        }
        return low - 1;
    }

    public static boolean isInstrumental(List<Line> lines) {
        return lines.stream().anyMatch(line -> line.text().matches("(?i)\\s*(?:纯音乐[，,、 ]*(?:请欣赏|无歌词)?|此歌曲为没有填词的纯音乐[，,、 ]*请您欣赏|instrumental)\\s*[。.!！]?\\s*"));
    }

    public record Line(long timeMs, String text) {}
}
