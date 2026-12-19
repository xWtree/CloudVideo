package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.ClientPacketHandler;
import com.github.squi2rel.vp.ClientPermissionCache;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.network.ByteBufUtils;
import com.github.squi2rel.vp.permission.VideoPermissionAction;
import com.github.squi2rel.vp.provider.VideoUrlNormalizer;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.IdlePlayEntry;
import com.github.squi2rel.vp.video.VideoScreen;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class CloudVideoStandbySettings {
    private static final int GAP = CloudVideoPanelGrid.GAP;
    private static final int INSET = CloudVideoPanelGrid.INSET;
    private static final int HEADER_HEIGHT = 68;
    private static final int FORM_Y = 90;
    private static final int OPTIONS_Y = 134;
    private static final int LIST_Y = 182;
    private static final int ENTRY_STEP = 46;
    private static final int PRIORITY_WIDTH = 92;
    private static final int ADD_WIDTH = 84;
    private static final int ROW_ACTION_WIDTH = 66;

    private final ClientVideoScreen screen;
    private List<IdlePlayEntry> entries = List.of();
    private boolean random;
    private boolean expanded;
    private boolean editable;
    private boolean pending;
    private boolean controlsPending;
    private boolean dirty;
    private String url = "";
    private String priority = "0";

    CloudVideoStandbySettings(ClientVideoScreen screen) {
        this.screen = screen;
    }

    ClientVideoScreen screen() {
        return screen;
    }

    int height() {
        if (!expanded) return HEADER_HEIGHT;
        return LIST_Y + Math.max(1, screen.idlePlayEntries.size()) * ENTRY_STEP + 12;
    }

    boolean needsRefresh() {
        return dirty || editable != canEdit() || expanded && controlsPending != pending
                || expanded && (random != screen.idlePlayRandom || !entries.equals(screen.idlePlayEntries));
    }

    void init(CloudVideoAdvancedPanel panel, int x, int y, int width) {
        entries = expanded ? List.copyOf(screen.idlePlayEntries) : List.of();
        random = screen.idlePlayRandom;
        editable = canEdit();
        controlsPending = pending;
        dirty = false;

        int left = x + INSET;
        int right = x + width - INSET;
        int buttonsWidth = 2 * ROW_ACTION_WIDTH + GAP;
        panel.button(expanded ? tr("standby_hide", "Collapse") : tr("standby_show", "Expand"),
                right - buttonsWidth, y + 18, buttonsWidth, button -> {
                    expanded = !expanded;
                    panel.refreshStandby();
                }).selected(expanded);
        if (!expanded) return;

        int priorityX = priorityX(right);
        var urlField = panel.textField(left, y + FORM_Y, priorityX - left - GAP, url,
                VideoScreen.MAX_IDLE_PLAY_URL_BYTES, VideoScreen::validIdlePlayUrlInput);
        urlField.setResponder(value -> url = value);
        urlField.active = editable && !pending;
        var priorityField = panel.textField(priorityX, y + FORM_Y, PRIORITY_WIDTH, priority, 3,
                value -> value.chars().allMatch(Character::isDigit));
        priorityField.setResponder(value -> priority = value);
        priorityField.active = editable && !pending;
        panel.button(VpTexts.tr("button.videoplayer.add", "Add"), right - ADD_WIDTH, y + FORM_Y, ADD_WIDTH, this::add)
                .active = editable && !pending;

        Component mode = random ? VpTexts.tr("label.videoplayer.random", "Random") : VpTexts.tr("label.videoplayer.sequential", "Sequential");
        panel.button(VpTexts.tr("label.videoplayer.mode_value", "Mode: %s", mode.getString()), left, y + OPTIONS_Y, buttonsWidth,
                button -> send(button, callback -> ClientPacketHandler.setIdlePlayMode(screen, !random, callback))).active = editable && !pending;
        panel.button(VpTexts.tr("button.videoplayer.clear", "Clear"), right - ROW_ACTION_WIDTH, y + OPTIONS_Y, ROW_ACTION_WIDTH,
                button -> send(button, callback -> ClientPacketHandler.clearIdlePlay(screen, callback))).danger(true).active =
                editable && !pending && !entries.isEmpty();

        int row = y + LIST_Y;
        for (IdlePlayEntry entry : entries) {
            int controls = right - 3 * ROW_ACTION_WIDTH - 2 * GAP;
            panel.button(tr("standby_priority_down", "Lower"), controls, row + 3, ROW_ACTION_WIDTH,
                    button -> send(button, callback -> ClientPacketHandler.adjustIdlePlayPriority(screen, entry.id(), -1, callback))).active =
                    editable && !pending && entry.priority() > IdlePlayEntry.MIN_PRIORITY;
            panel.button(tr("standby_priority_up", "Raise"), controls + ROW_ACTION_WIDTH + GAP, row + 3, ROW_ACTION_WIDTH,
                    button -> send(button, callback -> ClientPacketHandler.adjustIdlePlayPriority(screen, entry.id(), 1, callback))).active =
                    editable && !pending && entry.priority() < IdlePlayEntry.MAX_PRIORITY;
            panel.button(VpTexts.tr("button.videoplayer.remove", "Remove"), right - ROW_ACTION_WIDTH, row + 3, ROW_ACTION_WIDTH,
                    button -> send(button, callback -> ClientPacketHandler.removeIdlePlay(screen, entry.id(), callback))).danger(true).active =
                    editable && !pending;
            row += ENTRY_STEP;
        }
    }

    void draw(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
        CloudVideoPanelGrid.section(graphics, font, tr("standby_playback", "Standby playback"), x, y, width, height());
        int left = x + INSET;
        int right = x + width - INSET;
        CloudVideoSkin.label(graphics, font, CloudVideoScreen.tr("standby_count", "%s items", screen.idlePlayEntries.size()),
                left, y + 45, right - left - 2 * ROW_ACTION_WIDTH - 2 * GAP, CloudVideoSkin.MUTED);
        if (!expanded) return;

        int priorityX = priorityX(right);
        CloudVideoSkin.label(graphics, font, tr("standby_url", "Media URL"), left, y + FORM_Y - 10,
                priorityX - left - GAP, CloudVideoSkin.MUTED);
        CloudVideoSkin.label(graphics, font, VpTexts.tr("label.videoplayer.priority", "Priority"), priorityX, y + FORM_Y - 10,
                PRIORITY_WIDTH, CloudVideoSkin.MUTED);

        int row = y + LIST_Y;
        int textWidth = right - left - 3 * (ROW_ACTION_WIDTH + GAP);
        for (IdlePlayEntry entry : entries) {
            graphics.fill(left, row - 2, right, row - 1, CloudVideoSkin.LINE);
            CloudVideoSkin.label(graphics, font, Component.literal(entry.url()), left, row + 10, textWidth, CloudVideoSkin.TEXT);
            String owner = entry.legacyOwner()
                    ? VpTexts.tr("label.videoplayer.idle_play_legacy_owner", "Unknown (legacy config)").getString()
                    : entry.addedByName();
            CloudVideoSkin.label(graphics, font, VpTexts.tr("label.videoplayer.idle_play_entry_meta",
                    "Added by: %s | Priority: %s", owner, entry.priority()), left, row + 26, textWidth, CloudVideoSkin.MUTED);
            row += ENTRY_STEP;
        }
        if (entries.isEmpty()) {
            CloudVideoSkin.label(graphics, font, tr("standby_empty", "No standby media"),
                    left, row + 12, right - left, CloudVideoSkin.MUTED);
        }
    }

    private int priorityX(int right) {
        return right - ADD_WIDTH - GAP - PRIORITY_WIDTH;
    }

    private boolean canEdit() {
        return screen.area != null && screen.area.getScreen(screen.name) == screen
                && ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.SET_IDLE_PLAY, screen);
    }

    private void add(VpButtonWidget button) {
        if (pending || !canEdit()) return;
        String submitted = url;
        String normalized = VideoUrlNormalizer.normalizeSubmittedUrl(submitted);
        if (normalized.isEmpty()) {
            showError(VpTexts.tr("error.videoplayer.idle_play_url_empty", "IdlePlay URL must not be empty"));
            return;
        }
        if (!VideoScreen.validIdlePlayUrl(normalized)) {
            showError(VpTexts.tr("error.videoplayer.idle_play_url_too_long", "IdlePlay URL must not exceed %s UTF-8 bytes", VideoScreen.MAX_IDLE_PLAY_URL_BYTES));
            return;
        }
        if (screen.idlePlayEntries.size() >= VideoScreen.MAX_IDLE_PLAY_ITEMS) {
            showError(VpTexts.tr("error.videoplayer.idle_play_too_many", "IdlePlay can contain at most %s entries", VideoScreen.MAX_IDLE_PLAY_ITEMS));
            return;
        }
        int totalBytes = ByteBufUtils.utf8Length(normalized);
        for (IdlePlayEntry entry : screen.idlePlayEntries) totalBytes += ByteBufUtils.utf8Length(entry.url());
        if (totalBytes > VideoScreen.MAX_IDLE_PLAY_TOTAL_BYTES) {
            showError(VpTexts.tr("error.videoplayer.idle_play_payload_too_large", "IdlePlay URLs must not exceed %s UTF-8 bytes in total", VideoScreen.MAX_IDLE_PLAY_TOTAL_BYTES));
            return;
        }
        int value;
        try {
            value = priority.isBlank() ? 0 : Integer.parseInt(priority);
        } catch (NumberFormatException ignored) {
            value = -1;
        }
        if (value < IdlePlayEntry.MIN_PRIORITY || value > IdlePlayEntry.MAX_PRIORITY) {
            showError(VpTexts.tr("error.videoplayer.idle_play_priority_invalid", "Priority must be between 0 and 100"));
            return;
        }
        int entryPriority = value;
        send(button, callback -> ClientPacketHandler.addIdlePlay(screen, normalized, entryPriority, result -> {
            if (!ClientPacketHandler.failed(result) && url.equals(submitted)) {
                url = "";
                dirty = true;
            }
            callback.accept(result);
        }));
    }

    private void send(VpButtonWidget button, Consumer<Consumer<ClientPacketHandler.RequestResult>> request) {
        if (pending || !canEdit()) return;
        pending = true;
        request.accept(result -> {
            pending = false;
            if (ClientPacketHandler.denied(result)) button.showPermissionDenied();
        });
    }

    private static void showError(Component message) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendSystemMessage(message.copy().withStyle(ChatFormatting.RED));
    }

    private static Component tr(String key, String fallback) {
        return CloudVideoScreen.tr(key, fallback);
    }
}
