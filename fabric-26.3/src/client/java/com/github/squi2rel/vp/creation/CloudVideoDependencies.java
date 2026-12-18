package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.NativeDownloadConfig;
import com.github.squi2rel.vp.NativePackageManager;
import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.VideoPlayerMain;
import com.github.squi2rel.vp.YtDlpManager;
import com.github.squi2rel.vp.i18n.VpTranslation;
import com.github.squi2rel.vp.i18n.VpTranslations;
import com.github.squi2rel.vp.video.MpvVideoBackend;
import com.github.squi2rel.vp.video.VideoBackends;
import com.github.squi2rel.vp.video.VlcDecoder;
import net.minecraft.client.Minecraft;

import java.util.concurrent.CompletableFuture;

final class CloudVideoDependencies {
    private static boolean checked;
    // 下载线程只发布快照。界面读取最新状态，无须为每个数据块调度一次渲染线程回调。
    private static volatile State state = new State(false, false, "", null,
            VpTranslation.of("cloudvideo.dependencies.pending", "Dependencies have not been checked"));

    private CloudVideoDependencies() {}

    static void checkOnFirstOpen() {
        if (checked) return;
        checked = true;
        start(VideoPlayerMain.android ? VideoBackends.VLC : VideoBackends.normalize(VideoPlayerClient.config.videoBackend), Action.CHECK);
    }

    static State state() {
        return state;
    }

    static void inform(VpTranslation message) {
        if (!state.running()) state = new State(false, false, "", null, message);
    }

    static void start(String backend, Action action) {
        if (state.running()) return;
        boolean tool = YtDlpManager.TOOL_NAME.equals(backend);
        String platform = tool ? NativeDownloadConfig.platformKey() : NativePackageManager.selectedPlatform(backend);
        String proxy = VideoPlayerClient.config.nativeDownloadProxy;
        NativeDownloadConfig downloads = VideoPlayerClient.nativeDownloadConfig();
        state = new State(true, false, backend, null, action == Action.CHECK
                ? VpTranslation.of("cloudvideo.dependencies.checking", "Checking playback dependencies…")
                : VpTranslation.of("message.videoplayer.native.prepare_download", "Preparing download"));
        NativePackageManager.ProgressListener progress =
                update -> state = new State(true, false, backend, update, update.message());
        CompletableFuture.supplyAsync(() -> tool
                ? toolInstallation(downloads, platform, proxy, progress)
                : install(backend, action, downloads, platform, proxy, progress)
        ).whenComplete((outcome, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                state = new State(false, false, backend, state.progress(), VpTranslations.from(error,
                        "cloudvideo.dependencies.failed", "Playback dependency check failed. Try automatic repair."));
                return;
            }
            if (tool && outcome.ready()) {
                VideoPlayerClient.config.mpvYtdlPath = "";
            }
            state = new State(false, outcome.ready(), backend, state.progress(), outcome.message());
            if (tool && outcome.ready()) VideoPlayerClient.saveConfig();
        }));
    }

    private static Outcome install(String backend, Action action, NativeDownloadConfig downloads,
                                   String platform, String proxy, NativePackageManager.ProgressListener progress) {
        boolean mpv = VideoBackends.MPV.equals(backend);
        if (action == Action.CHECK && (mpv ? MpvVideoBackend.isAvailable() : VlcDecoder.isAvailable())) {
            return ready();
        }
        var sources = downloads.sources(backend, platform);
        var result = action == Action.REPAIR
                ? NativePackageManager.repairInstallation(backend, platform, sources, proxy, progress)
                : NativePackageManager.downloadAndInstall(backend, platform, sources, proxy, progress);
        if (!result.success()) return new Outcome(false, result.message());
        if (mpv ? MpvVideoBackend.isLoaded() : VlcDecoder.isLoaded()) {
            return new Outcome(true,
                    VpTranslation.of("cloudvideo.dependencies.restart", "Playback dependencies installed. Restart Minecraft to use the update."));
        }
        if (mpv) MpvVideoBackend.resetAvailability();
        else VlcDecoder.resetLoadState();
        return (mpv ? MpvVideoBackend.isAvailable() : VlcDecoder.isAvailable()) ? ready()
                : new Outcome(false, VpTranslation.of("cloudvideo.dependencies.load_failed",
                        "Dependencies installed, but the playback backend could not load."));
    }

    private static Outcome toolInstallation(NativeDownloadConfig config, String platform, String proxy,
                                            NativePackageManager.ProgressListener progress) {
        var result = YtDlpManager.downloadAndInstall(config, platform, proxy, progress);
        return new Outcome(result.success(), result.message());
    }

    private static Outcome ready() {
        return new Outcome(true, VpTranslation.of("cloudvideo.dependencies.ready", "Playback dependencies are ready"));
    }

    enum Action { CHECK, DOWNLOAD, REPAIR }

    record State(boolean running, boolean ready, String backend, NativePackageManager.DownloadProgress progress,
                 VpTranslation message) {}

    private record Outcome(boolean ready, VpTranslation message) {}
}
