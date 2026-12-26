package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Call;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Page;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Video;
import com.github.squi2rel.vp.provider.music.CloudMusicCatalog;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.VideoParams;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.net.URI;
import java.util.List;
import java.util.Objects;

final class CloudVideoMusicRecord {
    private static final long REVOLUTION_NS = 1_800_000_000L;
    private static final long MAX_FRAME_NS = 75_000_000L;

    private final CloudVideoCovers covers = new CloudVideoCovers();
    private Call<Page> lookup;
    private URI cover;
    private String recordUrl;
    private String playingTitle;
    private boolean spinning;
    private boolean playingPaused;
    private long phase;
    private long lastFrame;

    void update(ClientVideoScreen screen, Video selection) {
        var player = screen == null ? null : screen.player;
        var info = screen == null ? null : screen.currentPlaybackInfo();
        boolean playing = player != null && info != null && !info.path().isBlank()
                && VideoParams.isAudioOnly(info.params()) && (player.getProgress() > 0L || player.isPaused());
        String url = selection != null ? selection.url() : playing ? info.rawPath() : null;
        boolean selectedIsPlaying = playing && (selection == null
                || CloudMusicCatalog.trackKey(info.rawPath()).equals(CloudMusicCatalog.trackKey(url)));
        boolean moving = selectedIsPlaying && !player.isPaused();
        if (spinning != moving) lastFrame = 0L;
        spinning = moving;
        playingTitle = playing ? info.name() : null;
        playingPaused = playing && player.isPaused();
        if (Objects.equals(recordUrl, url)) {
            if (selection != null && selection.cover() != null && !selection.cover().equals(cover)) {
                cancelLookup();
                setCover(selection.cover());
            }
            return;
        }

        recordUrl = url;
        cancelLookup();
        phase = 0L;
        lastFrame = 0L;
        if (url == null || url.isBlank()) {
            setCover(null);
            return;
        }
        if (selection != null && selection.cover() != null) {
            setCover(selection.cover());
            return;
        }
        setCover(null);
        if (!CloudMusicCatalog.isMusicLink(url)) return;
        var call = CloudMusicCatalog.fetch(url, 1, CloudMusicCatalog.isKuGouLink(url));
        lookup = call;
        call.result().whenComplete((result, failure) -> Minecraft.getInstance().execute(() -> {
            if (lookup != call) return;
            lookup = null;
            if (failure == null && !result.videos().isEmpty()) setCover(result.videos().getFirst().cover());
        }));
    }

    Component playingLabel() {
        if (playingTitle == null) return Component.empty();
        return !playingPaused ? CloudVideoScreen.tr("record_playing", "Now playing · %s", playingTitle)
                : CloudVideoScreen.tr("record_paused", "Paused · %s", playingTitle);
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, int size) {
        long now = System.nanoTime();
        if (spinning && lastFrame != 0L) phase = (phase + Math.clamp(now - lastFrame, 0L, MAX_FRAME_NS)) % REVOLUTION_NS;
        lastFrame = now;
        float angle = (float) (2.0 * Math.PI * phase / REVOLUTION_NS);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + size / 2f, y + size / 2f).rotate(angle);
        CloudVideoSkin.vinyl(graphics, -size / 2, -size / 2, size, covers.texture(cover));
        pose.popMatrix();
    }

    void close() {
        cancelLookup();
        covers.close();
        recordUrl = null;
        cover = null;
        playingTitle = null;
        spinning = false;
        playingPaused = false;
        phase = 0L;
        lastFrame = 0L;
    }

    private void setCover(URI next) {
        cover = next;
        covers.showImages(next == null ? List.of() : List.of(next));
    }

    private void cancelLookup() {
        if (lookup == null) return;
        var pending = lookup;
        lookup = null;
        pending.cancel();
    }
}
