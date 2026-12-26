package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.CloudMusicProvider;
import com.github.squi2rel.vp.provider.KuGouMusicProvider;
import com.github.squi2rel.vp.provider.VideoUrlNormalizer;
import com.github.squi2rel.vp.provider.music.CloudMusicCatalog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/** 每个本地账号独立一份，保存稳定的点播地址，不持久化媒体流、Cookie 或播放器对象。 */
final class CloudVideoFavorites {
    static final int LIMIT = 1000;
    private static final int MAX_FILE_SIZE = 6 * 1024 * 1024;
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Pattern VIDEO = Pattern.compile("^https?://(?:(?:www|m)\\.)?bilibili\\.com/video/(BV[a-zA-Z0-9]{10})/?(?:[?#].*)?$");
    private static final Pattern LIVE = Pattern.compile("^https?://live\\.bilibili\\.com/([1-9][0-9]{0,12})/?(?:[?#].*)?$");
    private static CloudVideoFavorites account;
    private final Path file;

    static CloudVideoFavorites forAccount(Path file) {
        if (account == null || !account.file.equals(file)) account = new CloudVideoFavorites(file);
        return account;
    }

    private List<Entry> entries = List.of();
    private CompletableFuture<List<Entry>> pending;
    private boolean loaded;
    private boolean failed;

    CloudVideoFavorites(Path file) {
        this.file = file;
        load();
    }

    enum Filter { ALL, VIDEO, MUSIC }

    record Entry(String url, String title, String author, String cover, String duration) {
        Entry {
            url = canonical(url);
            title = clean(title, 320);
            author = clean(author, 160);
            duration = clean(duration, 18);
            cover = clean(cover, 1024);
            if (!safeCover(cover)) cover = "";
        }

        boolean music() { return CloudMusicCatalog.isMusicLink(url); }

        URI image() { return cover.isBlank() ? null : URI.create(cover); }

        boolean matches(Filter filter, String term) {
            if (filter != Filter.ALL && (filter == Filter.MUSIC) != music()) return false;
            return term.isEmpty() || title.toLowerCase(Locale.ROOT).contains(term)
                    || author.toLowerCase(Locale.ROOT).contains(term)
                    || url.toLowerCase(Locale.ROOT).contains(term);
        }
    }

    private static String clean(String value, int limit) {
        if (value == null) return "";
        String text = value.strip().replace('\n', ' ').replace('\r', ' ');
        return text.length() <= limit ? text : text.substring(0, limit);
    }

    private static boolean safeCover(String value) {
        if (value.isEmpty()) return false;
        try {
            URI uri = URI.create(value);
            return CloudMusicCatalog.isMusicCover(uri) || "https".equals(uri.getScheme()) && uri.getHost() != null
                    && uri.getHost().matches("i[0-9]+\\.hdslb\\.com") && uri.getPort() == -1
                    && uri.getRawUserInfo() == null && uri.getFragment() == null && uri.getRawQuery() == null
                    && uri.getPath().startsWith("/bfs/");
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    static String canonical(String source) {
        if (source == null || source.isBlank() || source.length() > 8192) return "";
        String link = source.strip();
        var video = VIDEO.matcher(link);
        if (video.matches()) {
            String normalized = "https://www.bilibili.com/video/" + video.group(1);
            int query = link.indexOf('?');
            return VideoUrlNormalizer.normalizeSubmittedUrl(query < 0 ? normalized : normalized + link.substring(query));
        }
        var room = LIVE.matcher(link);
        if (room.matches()) return "https://live.bilibili.com/" + room.group(1);
        var song = CloudMusicProvider.REGEX.matcher(link);
        if (song.find() && song.group(1).length() <= 19)
            return "https://music.163.com/song?id=" + song.group(1).replaceFirst("^0+(?!$)", "");
        String hash = KuGouMusicProvider.songHash(link);
        return hash.isEmpty() ? "" : KuGouMusicProvider.songLink(hash);
    }

    List<Entry> entries() { return entries; }
    boolean busy() { return pending != null; }
    boolean failed() { return failed; }
    boolean ready() { return loaded && !busy(); }
    boolean contains(String url) { return entries.stream().anyMatch(e -> e.url.equals(url)); }

    void load() {
        if (busy()) return;
        failed = false;
        pending = CompletableFuture.supplyAsync(() -> {
            try {
                return read(file);
            } catch (IOException failure) {
                throw new java.io.UncheckedIOException(failure);
            }
        });
    }

    // 客户端线程只在任务完成后接收快照，切换菜单也不会使一次写入覆盖下一次写入。
    boolean poll() {
        if (!busy() || !pending.isDone()) return false;
        failed = pending.isCompletedExceptionally();
        if (!failed) {
            entries = pending.getNow(entries);
            loaded = true;
        }
        pending = null;
        return true;
    }

    boolean toggle(Entry item) {
        if (!ready() || item.url.isBlank() || item.title.isBlank()) return false;
        var next = new ArrayList<>(entries);
        if (!next.removeIf(e -> e.url.equals(item.url))) {
            if (next.size() >= LIMIT) return false;
            next.addFirst(item);
        }
        var snapshot = List.copyOf(next);
        failed = false;
        pending = new CompletableFuture<>();
        var result = pending;
        // 一次最多一个写任务，退出游戏时允许最后一份快照写完。
        Thread.ofPlatform().name("CloudVideo favorites").daemon(false).start(() -> {
            try {
                save(file, snapshot);
                result.complete(snapshot);
            } catch (IOException | RuntimeException error) {
                result.completeExceptionally(error);
            }
        });
        return true;
    }

    private static List<Entry> read(Path path) throws IOException {
        if (Files.notExists(path)) return List.of();
        if (Files.size(path) > MAX_FILE_SIZE) throw new IOException("Oversized favorites file");
        var values = JSON.fromJson(Files.readString(path), Entry[].class);
        if (values == null || values.length > LIMIT) throw new IOException("Invalid favorites list");
        var byUrl = new LinkedHashMap<String, Entry>();
        for (var item : values) {
            if (item == null || item.url.isEmpty() || item.title.isBlank()) throw new IOException("Invalid favorite");
            byUrl.putIfAbsent(item.url, item);
        }
        return List.copyOf(byUrl.values());
    }

    private static void save(Path file, List<Entry> entries) throws IOException {
        Path folder = Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(folder, "favorites-", ".tmp");
        try {
            Files.writeString(temp, JSON.toJson(entries));
            if (Files.size(temp) > MAX_FILE_SIZE) throw new IOException("Oversized favorites file");
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
