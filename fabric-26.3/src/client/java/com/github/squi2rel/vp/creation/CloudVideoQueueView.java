package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.ScreenRenderer;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.provider.VideoInfo;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.VideoParams;
import com.github.squi2rel.vp.video.PlaybackQueue;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoQueueView {
    private static final int CURRENT_Y = 146;
    private static final int CURRENT_HEIGHT = 164;
    private static final int CURRENT_BOTTOM = CURRENT_Y + CURRENT_HEIGHT;
    static final int UPCOMING_Y = CURRENT_BOTTOM + 40;
    private static final int HEADER_HEIGHT = 38;
    private static final int ROW_HEIGHT = 41;
    private static final int PAD = 16;
    private static final int INDEX_WIDTH = 46;
    private static final int REQUESTER_WIDTH = 158;
    private static final int ACTION_WIDTH = 58;
    private static final int ACTION_GAP = 6;
    private static final int ACTIONS_WIDTH = 2 * ACTION_WIDTH + ACTION_GAP + PAD;

    record Action(int index, boolean pin) {}

    static Action actionAt(ClientVideoScreen screen, int x, int width, int footerY, int offset, int mouseX, int mouseY) {
        int first = UPCOMING_Y + HEADER_HEIGHT;
        if (mouseY < first || mouseY >= first + rows(footerY) * ROW_HEIGHT) return null;
        int row = (mouseY - first) / ROW_HEIGHT;
        int inRow = (mouseY - first) % ROW_HEIGHT;
        if (inRow < 7 || inRow >= 34) return null;
        int index = 1 + row + Math.clamp(offset, 0, maxOffset(screen, footerY));
        if (index > upcomingCount(screen)) return null;
        int actionsX = x + width - PAD - 2 * ACTION_WIDTH - ACTION_GAP;
        if (index > 1 && mouseX >= actionsX && mouseX < actionsX + ACTION_WIDTH) return new Action(index, true);
        int removeX = actionsX + ACTION_WIDTH + ACTION_GAP;
        if (mouseX >= removeX && mouseX < removeX + ACTION_WIDTH) return new Action(index, false);
        return null;
    }

    private static void action(GuiGraphicsExtractor graphics, Font font, int x, int y, Component text, boolean hovered, boolean active) {
        rounded(graphics, x, y + 7, ACTION_WIDTH, 27, hovered && active ? HOVER : CARD);
        Component title = text(text);
        graphics.text(font, title, x + (ACTION_WIDTH - font.width(title)) / 2, y + ROW_HEIGHT / 2, active ? TEXT : MUTED, false);
    }
    private static final int PREVIEW_WIDTH = 250;
    private static final int PREVIEW_HEIGHT = 140;
    private static final float CURRENT_TITLE_SCALE = 1.38f;

    private CloudVideoQueueView() {}

    private static int rows(int footerY) {
        return Math.max(0, (footerY - UPCOMING_Y - HEADER_HEIGHT - 14) / ROW_HEIGHT);
    }

    static int maxOffset(ClientVideoScreen screen, int footerY) {
        return Math.max(0, upcomingCount(screen) - rows(footerY));
    }

    static int upcomingCount(ClientVideoScreen screen) {
        return screen == null ? 0 : Math.max(0, screen.infos.size() - 1);
    }

    static Component draw(GuiGraphicsExtractor graphics, Font font, ClientVideoScreen screen,
                          int x, int width, int footerY, int offset, int mouseX, int mouseY, Component unavailable, boolean enabled) {
        VideoInfo current = screen == null ? null : screen.infos.peek();
        if (current == null) {
            card(graphics, x, CURRENT_Y, width, 70, SIDEBAR);
            rounded(graphics, x + PAD, CURRENT_Y + 17, 36, 36, CARD);
            Icon.QUEUE.draw(graphics, x + PAD + 8, CURRENT_Y + 25, 20, ACCENT);
            Component empty = screen == null ? VpTexts.tr("cloudvideo.queue_select_screen", "Select a screen to view its queue")
                    : VpTexts.tr("cloudvideo.empty_queue", "No videos in this screen’s queue");
            label(graphics, font, empty, x + 66, CURRENT_Y + 35, width - 82, MUTED);
            return null;
        }

        Component hoveredLabel = drawCurrent(graphics, font, screen, current, x, width, mouseX, mouseY);
        int waiting = upcomingCount(screen);
        int headingY = CURRENT_BOTTOM + 20;
        label(graphics, font, semibold(VpTexts.tr("cloudvideo.queue_up_next", "Up next")), x, headingY, width - 120, TEXT);
        if (waiting == 0) {
            card(graphics, x, UPCOMING_Y, width, ROW_HEIGHT + 4, SIDEBAR);
            label(graphics, font, VpTexts.tr("cloudvideo.no_up_next", "No upcoming videos"),
                    x + PAD, UPCOMING_Y + (ROW_HEIGHT + 4) / 2, width - 2 * PAD, MUTED);
            return hoveredLabel;
        }
        var count = text(VpTexts.tr("cloudvideo.queue_item_count", "%s queued", waiting));
        int countWidth = font.width(count);
        rounded(graphics, x + width - countWidth - 18, headingY - 12, countWidth + 18, 24, CARD);
        graphics.text(font, count, x + width - countWidth - 9, headingY, MUTED, false);

        int visible = rows(footerY);
        int start = Math.clamp(offset, 0, maxOffset(screen, footerY));
        int drawnRows = Math.min(waiting, visible);
        int firstRowY = UPCOMING_Y + HEADER_HEIGHT;
        int titleX = x + PAD + INDEX_WIDTH;
        int requesterX = x + width - PAD - REQUESTER_WIDTH - ACTIONS_WIDTH;
        int titleWidth = requesterX - titleX - PAD;
        card(graphics, x, UPCOMING_Y, width, HEADER_HEIGHT + drawnRows * ROW_HEIGHT + 2, SIDEBAR);
        rounded(graphics, x + 6, UPCOMING_Y + 5, width - 12, HEADER_HEIGHT - 10, CARD);
        label(graphics, font, Component.literal("#"), x + PAD + 6, UPCOMING_Y + HEADER_HEIGHT / 2, INDEX_WIDTH - 12, MUTED);
        label(graphics, font, VpTexts.tr("cloudvideo.queue_title", "Title"),
                titleX, UPCOMING_Y + HEADER_HEIGHT / 2, titleWidth, MUTED);
        label(graphics, font, VpTexts.tr("cloudvideo.queue_requester", "Added by"),
                requesterX, UPCOMING_Y + HEADER_HEIGHT / 2, REQUESTER_WIDTH - 8, MUTED);

        int index = 0;
        for (VideoInfo video : screen.infos) {
            if (index > start + visible) break;
            if (index > start) {
                int y = firstRowY + (index - start - 1) * ROW_HEIGHT;
                if (index > start + 1) graphics.fill(x + PAD, y, x + width - PAD, y + 1, LINE);
                var title = Component.literal(video.name());
                var requester = Component.literal(video.playerName());
                if (mouseX >= x + 4 && mouseX < x + width - 10 && mouseY >= y && mouseY < y + ROW_HEIGHT) {
                    rounded(graphics, x + 6, y + 3, width - 16, ROW_HEIGHT - 6, HOVER);
                    if (mouseX >= requesterX) hoveredLabel = clippedLabel(font, requester, REQUESTER_WIDTH - 8);
                    else if (mouseX >= titleX) hoveredLabel = clippedLabel(font, title, titleWidth);
                }
                int centerY = y + ROW_HEIGHT / 2;
                boolean played = PlaybackQueue.wasPlayed(screen.visibleQueueRevision, index);
                if (index == 1 && !played) rounded(graphics, x + PAD - 2, centerY - 12, 28, 24, FOCUS);
                var number = text(Component.literal(Integer.toString(index)));
                graphics.text(font, number, x + PAD + 12 - font.width(number) / 2, centerY, played ? DISABLED : index == 1 ? ACCENT : MUTED, false);
                int captionWidth = titleWidth;
                if (played) {
                    Component status = text(VpTexts.tr("cloudvideo.already_played", "Played"));
                    captionWidth -= font.width(status) + 18;
                    graphics.text(font, status, titleX + captionWidth + 14, centerY, DISABLED, false);
                }
                label(graphics, font, title, titleX, centerY, captionWidth, played ? DISABLED : TEXT);
                label(graphics, font, requester, requesterX, centerY, REQUESTER_WIDTH - 8, played ? DISABLED : MUTED);
                int pinX = x + width - PAD - 2 * ACTION_WIDTH - ACTION_GAP;
                int deleteX = pinX + ACTION_WIDTH + ACTION_GAP;
                boolean mouseRow = mouseY >= y + 7 && mouseY < y + 34;
                boolean overPin = mouseRow && mouseX >= pinX && mouseX < pinX + ACTION_WIDTH;
                boolean overDelete = mouseRow && mouseX >= deleteX && mouseX < deleteX + ACTION_WIDTH;
                action(graphics, font, pinX, y, VpTexts.tr("cloudvideo.queue_pin", "Top"), overPin, enabled && index > 1);
                action(graphics, font, deleteX, y, VpTexts.tr("cloudvideo.queue_remove", "Remove"), overDelete, enabled);
                if ((overPin || overDelete) && unavailable != null) hoveredLabel = unavailable;
            }
            index++;
        }
        scrollbar(graphics, x + width - 8, firstRowY + 4, drawnRows * ROW_HEIGHT - 8, waiting, drawnRows, start);
        return hoveredLabel;
    }

    private static Component drawCurrent(GuiGraphicsExtractor graphics, Font font, ClientVideoScreen screen,
                                         VideoInfo current, int x, int width, int mouseX, int mouseY) {
        var player = screen.player;
        // 队列更新只携带标题和点播者，视频源由播放消息单独同步。
        VideoInfo playback = screen.currentPlaybackInfo();
        boolean sameVideo = player != null && playback != null && !screen.isIdlePlaying() && playback.name().equals(current.name())
                && playback.playerName().equals(current.playerName());
        var texture = sameVideo && player.hasVideoFrame() ? ScreenRenderer.textureIdentifier(player.getTextureId()) : null;
        boolean audioPlaying = sameVideo && !playback.path().isBlank() && VideoParams.isAudioOnly(playback.params())
                && (player.getProgress() > 0 || player.isPaused());
        card(graphics, x, CURRENT_Y, width, CURRENT_HEIGHT, SIDEBAR);
        int previewX = x + 12;
        int previewY = CURRENT_Y + 12;
        if (texture != null) {
            card(graphics, previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT, BASE);
            float scale = Math.min(PREVIEW_WIDTH / (float) player.getWidth(), PREVIEW_HEIGHT / (float) player.getHeight());
            int videoWidth = Math.max(1, Math.round(player.getWidth() * scale));
            int videoHeight = Math.max(1, Math.round(player.getHeight() * scale));
            image(graphics, texture, previewX + (PREVIEW_WIDTH - videoWidth) / 2, previewY + (PREVIEW_HEIGHT - videoHeight) / 2,
                    videoWidth, videoHeight, player.flippedX(), player.flippedY());
        } else {
            previewBackdrop(graphics, previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT);
            int centerX = previewX + PREVIEW_WIDTH / 2;
            int centerY = previewY + PREVIEW_HEIGHT / 2;
            rounded(graphics, centerX - 26, centerY - 26, 52, 52, FOCUS);
            Icon icon = audioPlaying ? Icon.MUSIC : Icon.PLAY;
            icon.draw(graphics, centerX - 13, centerY - 13, 26, ACCENT);
        }
        int captionX = previewX + PREVIEW_WIDTH + 24;
        int captionWidth = x + width - captionX - 24;
        Component state = texture == null && !audioPlaying ? VpTexts.tr("cloudvideo.preparing_video", "Preparing playback")
                : player.isPaused() ? VpTexts.tr("cloudvideo.paused_video", "Paused")
                : VpTexts.tr("cloudvideo.now_playing", "Now playing");
        rounded(graphics, captionX, CURRENT_Y + 27, 7, 7, ACCENT);
        label(graphics, font, state, captionX + 16, CURRENT_Y + 31, captionWidth - 16, ACCENT);
        var pose = graphics.pose();
        int titleY = CURRENT_Y + 70;
        int titleWidth = (int) (captionWidth / CURRENT_TITLE_SCALE);
        Component title = semibold(Component.literal(current.name()));
        pose.pushMatrix();
        pose.translate(captionX, titleY).scale(CURRENT_TITLE_SCALE);
        label(graphics, font, title, 0, 0, titleWidth, TEXT);
        pose.popMatrix();
        if (!current.playerName().isBlank()) {
            label(graphics, font, VpTexts.tr("cloudvideo.queued_by", "Added by %s", current.playerName()),
                    captionX, CURRENT_Y + 101, captionWidth, MUTED);
        }
        if ((texture != null || audioPlaying) && current.seekable()) {
            long total = player.getTotalProgress();
            if (total <= 0) total = playback.durationMs();
            if (total > 0) {
                rounded(graphics, captionX, CURRENT_Y + 132, captionWidth, 5, FOCUS);
                int progressWidth = (int) Math.round(captionWidth * Math.clamp(player.getProgress() / (double) total, 0.0, 1.0));
                if (progressWidth > 0) rounded(graphics, captionX, CURRENT_Y + 132, progressWidth, 5, ACCENT);
            }
        }
        return mouseX >= captionX && mouseX < captionX + captionWidth && Math.abs(mouseY - titleY) <= 14
                ? clippedLabel(font, title, titleWidth) : null;
    }
}
