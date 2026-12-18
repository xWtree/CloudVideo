package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.NativeDownloadConfig;
import com.github.squi2rel.vp.NativePackageManager;
import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.i18n.VpTranslation;
import com.github.squi2rel.vp.video.MpvVideoBackend;
import com.github.squi2rel.vp.video.VideoBackends;
import com.github.squi2rel.vp.video.VlcDecoder;
import net.minecraft.client.Minecraft;
import java.util.concurrent.CompletableFuture;

final class CloudVideoDependencies {
    private static boolean checked;
    private static boolean running;
    private static volatile VpTranslation status = VpTranslation.of("cloudvideo.dependencies.pending", "Dependencies have not been checked");

    private CloudVideoDependencies() {}

    static void checkOnFirstOpen() {
        if (checked) return;
        checked = true;
        start(false);
    }

    static void repair() {
        start(true);
    }

    static boolean running() {
        return running;
    }

    static VpTranslation status() {
        return status;
    }

    private static void start(boolean repair) {
        if (running) return;
        running = true;
        String backend = VideoBackends.normalize(VideoPlayerClient.config.videoBackend);
        String platform = NativePackageManager.selectedPlatform(backend);
        String proxy = VideoPlayerClient.config.nativeDownloadProxy;
        status = VpTranslation.of("cloudvideo.dependencies.checking", "Checking playback dependencies…");
        CompletableFuture.supplyAsync(() -> install(backend, platform, proxy, repair)).whenComplete((message, error) ->
                Minecraft.getInstance().execute(() -> {
                    running = false;
                    status = error == null ? message : VpTranslation.of("cloudvideo.dependencies.failed", "Playback dependency check failed. Try automatic repair.");
                }));
    }

    private static VpTranslation install(String backend, String platform, String proxy, boolean repair) {
        boolean mpv = VideoBackends.MPV.equals(backend);
        boolean available = mpv ? MpvVideoBackend.isAvailable() : VlcDecoder.isAvailable();
        if (!repair && available) return ready();
        var sources = NativeDownloadConfig.load().sources(backend, platform);
        NativePackageManager.ProgressListener progress = update -> status = update.message();
        var result = repair
                ? NativePackageManager.repairInstallation(backend, platform, sources, proxy, progress)
                : NativePackageManager.downloadAndInstall(backend, platform, sources, proxy, progress);
        if (!result.success()) return result.message();
        if (mpv ? MpvVideoBackend.isLoaded() : VlcDecoder.isLoaded()) {
            return VpTranslation.of("cloudvideo.dependencies.restart", "Playback dependencies installed. Restart Minecraft to use the update.");
        }
        if (mpv) MpvVideoBackend.resetAvailability();
        else VlcDecoder.resetLoadState();
        return (mpv ? MpvVideoBackend.isAvailable() : VlcDecoder.isAvailable()) ? ready()
                : VpTranslation.of("cloudvideo.dependencies.load_failed", "Dependencies installed, but the playback backend could not load.");
    }

    private static VpTranslation ready() {
        return VpTranslation.of("cloudvideo.dependencies.ready", "Playback dependencies are ready");
    }
}
