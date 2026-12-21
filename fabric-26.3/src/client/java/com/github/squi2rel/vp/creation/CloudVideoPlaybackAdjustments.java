package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.MpvVideoBackend;
import com.github.squi2rel.vp.video.ScreenVolumeCache;
import com.github.squi2rel.vp.video.VideoBackends;
import com.github.squi2rel.vp.video.VideoPlayer;
import java.util.function.Consumer;

import static com.github.squi2rel.vp.creation.CloudVideoPanelGrid.*;

final class CloudVideoPlaybackAdjustments {
    private CloudVideoPlaybackAdjustments() {}

    static boolean layout(int x, int y, int width, ClientVideoScreen screen, Consumer<VpSliderWidget> add, Runnable save) {
        var theme = CloudVideoSkin.panelTheme();
        var config = VideoPlayerClient.config;
        add.accept(new VpSliderWidget(x, y, columnWidth(width, 2, 0), CONTROL_HEIGHT,
                VpTexts.tr("label.videoplayer.brightness", "Brightness"), config.brightness,
                value -> {
                    config.brightness = value;
                    save.run();
                }, ignored -> {}, theme));
        boolean perScreen = screen != null && usesMpv(screen);
        var volume = new VpSliderWidget(columnX(x, width, 2, 1), y, columnWidth(width, 2, 1), CONTROL_HEIGHT,
                VpTexts.tr("label.videoplayer.volume", "Volume"), perScreen ? screen.volume : config.volume, value -> {
                    if (perScreen) {
                        screen.volume = value;
                        ScreenVolumeCache.put(screen, value);
                        if (screen.player instanceof VideoPlayer player) player.setVolume(value);
                    } else {
                        config.volume = value;
                        VideoPlayerClient.applyConfiguredVolume();
                    }
                    save.run();
                }, ignored -> {}, theme);
        add.accept(volume);
        return perScreen;
    }

    private static boolean usesMpv(ClientVideoScreen screen) {
        if (screen.player instanceof VideoPlayer player) {
            return VideoBackends.MPV.equals(player.backendName());
        }
        return VideoBackends.MPV.equals(VideoBackends.normalize(VideoPlayerClient.config.videoBackend)) && MpvVideoBackend.isAvailable();
    }
}
