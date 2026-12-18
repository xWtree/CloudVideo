package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.ScreenRenderer;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.provider.VideoInfo;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.VideoParams;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoQueueView {
    static final int UPCOMING_Y = 367;
    private static final int ROW_HEIGHT = 38;
    private static final int PREVIEW_WIDTH = 234;
    private static final int PREVIEW_HEIGHT = 132;

    private CloudVideoQueueView() {}

    static int rows(int footerY) {
        return (footerY - UPCOMING_Y - 8) / ROW_HEIGHT;
    }

    static int upcomingCount(ClientVideoScreen screen) {
        return screen == null ? 0 : Math.max(0, screen.infos.size() - 1);
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, ClientVideoScreen screen,
                     int x, int width, int footerY, int offset) {
        VideoInfo current = screen == null ? null : screen.infos.peek();
        if (current == null) {
            card(graphics, x, 170, width, 65, SIDEBAR);
            label(graphics, font, VpTexts.tr("cloudvideo.empty_queue", "No videos in this screen’s queue"),
                    x + 16, 202, width - 32, MUTED);
            return;
        }

        drawCurrent(graphics, font, screen, current, x, width);
        int waiting = upcomingCount(screen);
        label(graphics, font, VpTexts.tr("cloudvideo.up_next", "Up next · %s", waiting), x, 345, width, MUTED);
        if (waiting == 0) {
            label(graphics, font, VpTexts.tr("cloudvideo.no_up_next", "No upcoming videos"), x, UPCOMING_Y + 15, width, MUTED);
            return;
        }

        int visible = rows(footerY);
        int start = Math.clamp(offset, 0, Math.max(0, waiting - visible));
        int index = 0;
        for (VideoInfo video : screen.infos) {
            if (index > start + visible) break;
            if (index > start) {
                int y = UPCOMING_Y + (index - start - 1) * ROW_HEIGHT;
                rounded(graphics, x, y, width - 12, ROW_HEIGHT - 5, SIDEBAR);
                label(graphics, font, Component.literal(Integer.toString(index)), x + 13, y + 16, 36, MUTED);
                label(graphics, font, Component.literal(video.name()), x + 53, y + 16, width - 213, TEXT);
                label(graphics, font, Component.literal(video.playerName()), x + width - 150, y + 16, 124, MUTED);
            }
            index++;
        }
        if (waiting > visible) {
            int trackHeight = visible * ROW_HEIGHT - 5;
            int thumbHeight = Math.max(18, trackHeight * visible / waiting);
            int thumbY = UPCOMING_Y + (trackHeight - thumbHeight) * start / (waiting - visible);
            rounded(graphics, x + width - 5, UPCOMING_Y, 4, trackHeight, SIDEBAR);
            rounded(graphics, x + width - 5, thumbY, 4, thumbHeight, FOCUS);
        }
    }

    private static void drawCurrent(GuiGraphicsExtractor graphics, Font font, ClientVideoScreen screen,
                                    VideoInfo current, int x, int width) {
        var player = screen.player;
        // 队列更新只携带标题和点播者，视频源由播放消息单独同步。
        VideoInfo playback = screen.currentPlaybackInfo();
        boolean sameVideo = player != null && !screen.isIdlePlaying() && playback.name().equals(current.name())
                && playback.playerName().equals(current.playerName());
        var texture = sameVideo && player.hasVideoFrame() ? ScreenRenderer.textureIdentifier(player.getTextureId()) : null;
        boolean audioPlaying = sameVideo && !playback.path().isBlank() && VideoParams.isAudioOnly(playback.params())
                && (player.getProgress() > 0 || player.isPaused());
        card(graphics, x, 169, width, 153, SIDEBAR);
        int previewX = x + 12;
        int previewY = 180;
        rounded(graphics, previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT, BASE);
        if (texture != null) {
            float scale = Math.min(PREVIEW_WIDTH / (float) player.getWidth(), PREVIEW_HEIGHT / (float) player.getHeight());
            int videoWidth = Math.max(1, Math.round(player.getWidth() * scale));
            int videoHeight = Math.max(1, Math.round(player.getHeight() * scale));
            image(graphics, texture, previewX + (PREVIEW_WIDTH - videoWidth) / 2, previewY + (PREVIEW_HEIGHT - videoHeight) / 2,
                    videoWidth, videoHeight, player.flippedX(), player.flippedY());
        } else if (audioPlaying) {
            musicIcon(graphics, previewX + (PREVIEW_WIDTH - 40) / 2, previewY + (PREVIEW_HEIGHT - 40) / 2, 40, ACCENT);
        } else {
            triangle(graphics, previewX + (PREVIEW_WIDTH - 18) / 2, previewY + (PREVIEW_HEIGHT - 18) / 2, 18, MUTED);
        }
        int captionX = previewX + PREVIEW_WIDTH + 16;
        int captionWidth = x + width - captionX - 18;
        Component state = texture == null && !audioPlaying ? VpTexts.tr("cloudvideo.preparing_video", "Preparing playback")
                : player.isPaused() ? VpTexts.tr("cloudvideo.paused_video", "Paused")
                : VpTexts.tr("cloudvideo.now_playing", "Now playing");
        label(graphics, font, state, captionX, 197, captionWidth, ACCENT);
        label(graphics, font, semibold(Component.literal(current.name())), captionX, 231, captionWidth, TEXT);
        if (!current.playerName().isBlank()) {
            label(graphics, font, VpTexts.tr("cloudvideo.queued_by", "Added by %s", current.playerName()),
                    captionX, 259, captionWidth, MUTED);
        }
        if ((texture != null || audioPlaying) && current.seekable()) {
            long total = player.getTotalProgress();
            if (total <= 0) total = playback.durationMs();
            if (total > 0) {
                rounded(graphics, captionX, 284, captionWidth, 5, FOCUS);
                int progressWidth = (int) Math.round(captionWidth * Math.clamp(player.getProgress() / (double) total, 0.0, 1.0));
                if (progressWidth > 0) rounded(graphics, captionX, 284, progressWidth, 5, ACCENT);
            }
        }
    }
}
