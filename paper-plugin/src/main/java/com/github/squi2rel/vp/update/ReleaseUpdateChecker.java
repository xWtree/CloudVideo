package com.github.squi2rel.vp.update;

import com.github.squi2rel.vp.FoliaScheduler;
import com.github.squi2rel.vp.VideoPlayerMain;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class ReleaseUpdateChecker implements AutoCloseable {
    private static final String RELEASES = "https://github.com/xWtree/CloudVideo/releases";
    private static final URI API = URI.create("https://api.github.com/repos/xWtree/CloudVideo/releases/latest");
    private static final long CHECK_INTERVAL_TICKS = 6 * 60 * 60 * 20L;
    private static final Pattern VERSION = Pattern.compile("^v?([0-9]{1,9})\\.([0-9]{1,9})\\.([0-9]{1,9})$");

    private final String currentVersion;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private FoliaScheduler.TaskHandle timer = FoliaScheduler.TaskHandle.NONE;
    private CompletableFuture<HttpResponse<String>> request;
    private String lastNotice;
    private boolean closed;

    private ReleaseUpdateChecker(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public static ReleaseUpdateChecker start(String currentVersion) {
        var checker = new ReleaseUpdateChecker(currentVersion);
        // 全局调度器只负责定时触发，网络请求与解析均在后台执行。
        checker.timer = FoliaScheduler.runGlobalFixedRate(checker::check, 20L, CHECK_INTERVAL_TICKS);
        return checker;
    }

    private synchronized void check() {
        if (closed || request != null) return;
        var query = HttpRequest.newBuilder(API).timeout(Duration.ofSeconds(12))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CloudVideo-UpdateChecker")
                .build();
        var pending = client.sendAsync(query, ignored -> HttpResponse.BodySubscribers.limiting(
                HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8), 512 * 1024));
        request = pending;
        pending.whenCompleteAsync((response, error) -> handle(pending, response, error));
    }

    private synchronized void handle(CompletableFuture<HttpResponse<String>> pending, HttpResponse<String> response, Throwable error) {
        if (closed || request != pending) return;
        request = null;
        if (error != null) {
            VideoPlayerMain.LOGGER.debug("CloudVideo 更新检查暂不可用", error);
            return;
        }
        if (response.statusCode() != 200) return;

        try {
            var release = JsonParser.parseString(response.body()).getAsJsonObject();
            String tag = release.get("tag_name").getAsString();
            if (isNewer(tag, currentVersion) && !tag.equals(lastNotice)) {
                lastNotice = tag;
                VideoPlayerMain.LOGGER.info("CloudVideo 有新版本 {}（当前 {}）。发行页 {}", tag, currentVersion, RELEASES);
            }
        } catch (RuntimeException malformed) {
            VideoPlayerMain.LOGGER.debug("GitHub Releases 返回了无效的版本数据", malformed);
        }
    }

    static boolean isNewer(String latest, String current) {
        var remote = VERSION.matcher(latest);
        var local = VERSION.matcher(current);
        if (!remote.matches() || !local.matches()) return false;
        for (int part = 1; part <= 3; part++) {
            int comparison = Integer.compare(Integer.parseInt(remote.group(part)), Integer.parseInt(local.group(part)));
            if (comparison != 0) return comparison > 0;
        }
        return false;
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        timer.cancel();
        if (request != null) {
            request.cancel(true);
            request = null;
        }
        client.shutdownNow();
    }
}
