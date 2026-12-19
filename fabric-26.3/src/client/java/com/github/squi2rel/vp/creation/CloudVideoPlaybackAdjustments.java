package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.MpvVideoBackend;
import com.github.squi2rel.vp.video.ScreenVolumeCache;
import com.github.squi2rel.vp.video.VideoBackends;
import com.github.squi2rel.vp.video.VideoPlayer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.github.squi2rel.vp.creation.CloudVideoPanelGrid.*;

final class CloudVideoPlaybackAdjustments {
    private CloudVideoPlaybackAdjustments() {}

    static void layout(int x, int y, int width, Supplier<ClientVideoScreen> target, Consumer<VpSliderWidget> add) {
        var theme = CloudVideoSkin.panelTheme();
        var config = VideoPlayerClient.config;
        add.accept(new VpSliderWidget(x, y, columnWidth(width, 2, 0), CONTROL_HEIGHT,
                VpTexts.tr("label.videoplayer.brightness", "Brightness"), config.brightness,
                value -> config.brightness = value, ignored -> VideoPlayerClient.saveConfig(), theme));
        ClientVideoScreen screen = target.get();
        boolean perScreen = screen != null && usesMpv(screen);
        var volume = new VpSliderWidget(columnX(x, width, 2, 1), y, columnWidth(width, 2, 1), CONTROL_HEIGHT,
                VpTexts.tr("label.videoplayer.volume", "Volume"), perScreen ? screen.volume : config.volume, value -> {
                    if (perScreen) {
                        ClientVideoScreen current = target.get();
                        if (current == null) return;
                        current.volume = value;
                        ScreenVolumeCache.put(current, value);
                        if (current.player instanceof VideoPlayer player) player.setVolume(value);
                    } else {
                        config.volume = value;
                        VideoPlayerClient.applyConfiguredVolume();
                    }
                }, ignored -> VideoPlayerClient.saveVolumeSettings(), theme);
        add.accept(volume);
    }

    private static boolean usesMpv(ClientVideoScreen screen) {
        if (screen.player instanceof VideoPlayer player) {
            return VideoBackends.MPV.equals(player.backendName());
        }
        return VideoBackends.MPV.equals(VideoBackends.normalize(VideoPlayerClient.config.videoBackend)) && MpvVideoBackend.isAvailable();
    }
}
