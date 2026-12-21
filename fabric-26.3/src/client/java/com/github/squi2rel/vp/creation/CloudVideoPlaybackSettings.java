package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.ClientPacketHandler;
import com.github.squi2rel.vp.provider.bilibili.BiliBiliVideoProvider;
import com.github.squi2rel.vp.provider.bilibili.BiliQuality;
import com.github.squi2rel.vp.NativeDownloadConfig;
import com.github.squi2rel.vp.NativePackageManager;
import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.VideoPlayerMain;
import com.github.squi2rel.vp.YtDlpManager;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.i18n.VpTranslation;
import com.github.squi2rel.vp.video.AudioChannelMode;
import com.github.squi2rel.vp.video.ScreenAudio;
import com.github.squi2rel.vp.video.VideoBackends;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;

import static com.github.squi2rel.vp.creation.CloudVideoScreen.tr;
import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoPlaybackSettings {
    static final int HEADER_Y = 112;
    private static final int OPTIONS_Y = 146;
    private static final int OPTIONS_HEIGHT = 84;
    private static final int DETAILS_Y = 246;
    private static final int TOOL_Y = 494;
    private static final int TOOL_HEIGHT = 112;
    private static final int HUD_BUTTON_WIDTH = 120;
    private static final int PLAYBACK_HUD_Y = 368;
    private static final int PROXY_Y = DETAILS_Y + 177;
    private static final int PROXY_INSET = 219;
    private static final int BOTTOM = 638;
    private static final int AUDIO_ROWS = 9;
    private static final int AUDIO_TOP = 312;
    private static final int AUDIO_STEP = 31;
    private static final int AUDIO_NAV_Y = 602;
    private static final int SAVE_DELAY_TICKS = 12;
    private static final ScreenAudio.Mode[] AUDIO_MODES = ScreenAudio.Mode.values();
    private static final int MAX_AUDIO_OFFSET = AUDIO_MODES.length - AUDIO_ROWS;
    private static final int INSET = 20;
    private static final int CONTROL = 32;
    private static final int OPTIONS_CONTROL_Y = OPTIONS_Y + (OPTIONS_HEIGHT - CONTROL) / 2;
    private static final int BACKEND_WIDTH = 78;
    private static final int PLATFORM_WIDTH = 220;
    private static final int BACKEND_GAP = 18;
    private static final int CHOICE_GAP = 8;
    private static final int CHANNEL_WIDTH = 138;
    private final CloudVideoDanmakuSettings danmaku = new CloudVideoDanmakuSettings();
    private final List<CloudVideoButton> downloadControls = new ArrayList<>();
    private final List<CloudVideoButton> audioControls = new ArrayList<>(AUDIO_ROWS);
    private final Map<String, Integer> sourceIndexes = new HashMap<>();
    private CloudVideoDependencies.State shownToolInstall;
    private EditBox proxyField;
    private EditBox ytDlpField;
    private CloudVideoButton previousEffect;
    private CloudVideoButton nextEffect;
    private String proxyDraft;
    private String ytDlpDraft;
    private int saveDelay;
    private boolean sliderDirty;
    private int soundOffset = -1;
    private Page page = Page.PLAYBACK;
    private Component volumeScope = Component.empty();

    Component title() {
        return page.title();
    }

    void layoutNavigation(CloudVideoScreen menu, int x, int width) {
        addPageButton(menu, x, 197, width, Page.PLAYBACK, Icon.SETTINGS);
        addPageButton(menu, x, 232, width, Page.AUDIO, Icon.MUSIC);
        addPageButton(menu, x, 267, width, Page.DANMAKU, Icon.SETTINGS);
        addPageButton(menu, x, 302, width, Page.DEPENDENCIES, Icon.SETTINGS);
    }

    boolean adjustmentsOpen() {
        return page == Page.PLAYBACK;
    }

    private void addPageButton(CloudVideoScreen menu, int x, int y, int width, Page target, Icon icon) {
        menu.button(x, y, width, 30, target.title(), false, page == target, () -> {
            if (page == target) return;
            show(menu, target);
        }).leadingIcon(icon);
    }

    void openPlayback(CloudVideoScreen menu) {
        show(menu, Page.PLAYBACK);
    }

    private void show(CloudVideoScreen menu, Page target) {
        flush();
        page = target;
        menu.layout();
    }

    void layout(CloudVideoScreen menu, int x, int width) {
        downloadControls.clear();
        audioControls.clear();
        proxyField = null;
        ytDlpField = null;
        previousEffect = null;
        nextEffect = null;
        switch (page) {
            case PLAYBACK -> layoutPlayback(menu, x, width);
            case AUDIO -> layoutAudio(menu, x, width);
            case DANMAKU -> danmaku.layout(menu, x, width, this::scheduleSliderSave);
            case DEPENDENCIES -> layoutDependencies(menu, x, width);
        }
        updateControls();
    }

    private void layoutPlayback(CloudVideoScreen menu, int x, int width) {
        var destination = menu.playbackDestination();
        boolean perScreen = CloudVideoPlaybackAdjustments.layout(x + INSET, OPTIONS_Y + 22, width - 2 * INSET,
                destination, menu::addPanelWidget, this::scheduleSliderSave);
        volumeScope = perScreen ? tr("volume_scope_screen", "Volume for %s", destination.name) : tr("volume_scope_global", "Global playback volume");
        int right = x + width - INSET;
        var config = VideoPlayerClient.config;
        int[] qualities = BiliQuality.options();
        for (int i = 0; i < qualities.length; i++) {
            int quality = qualities[i];
            int row = i / 5;
            int col = i % 5;
            var label = VpTexts.tr(BiliQuality.translationKey(quality), BiliQuality.fallbackLabel(quality));
            menu.button(right - 380 + col * 76, 272 + row * 39, 70, CONTROL, label, false,
                    BiliQuality.normalizeClient(config.bilibiliQuality) == quality, () -> {
                        config.bilibiliQuality = quality;
                        VideoPlayerClient.saveConfig();
                        var current = destination == null ? null : destination.currentPlaybackInfo();
                        if (current != null && BiliBiliVideoProvider.isBiliVideoRawPath(current.rawPath())) {
                            ClientPacketHandler.reloadQualityPlayback(destination);
                        }
                        menu.layout();
                    });
        }
        var hide = bossBarLabel(config.hideVideoBossBar);
        menu.button(right - HUD_BUTTON_WIDTH, PLAYBACK_HUD_Y + 11, HUD_BUTTON_WIDTH, CONTROL, hide, false, config.hideVideoBossBar, () -> {
            config.hideVideoBossBar = !config.hideVideoBossBar;
            VideoPlayerClient.saveConfig();
            menu.layout();
        });
    }

    private void layoutDependencies(CloudVideoScreen menu, int x, int width) {
        var config = VideoPlayerClient.config;
        if (proxyDraft == null) proxyDraft = Objects.toString(config.nativeDownloadProxy, "");
        if (ytDlpDraft == null) ytDlpDraft = Objects.toString(config.mpvYtdlPath, "");

        int left = x + INSET;
        int right = x + width - INSET;
        String backend = selectedBackend();
        int platformX = right - PLATFORM_WIDTH;
        int backendX = platformX - BACKEND_WIDTH - BACKEND_GAP;
        if (!VideoPlayerMain.android) {
            downloadControls.add(menu.button(backendX - BACKEND_WIDTH - CHOICE_GAP, OPTIONS_CONTROL_Y, BACKEND_WIDTH, CONTROL, Component.literal("MPV"), false,
                    VideoBackends.MPV.equals(backend), () -> selectBackend(menu, VideoBackends.MPV)));
        }
        downloadControls.add(menu.button(backendX, OPTIONS_CONTROL_Y, BACKEND_WIDTH, CONTROL, Component.literal("VLC"), false,
                VideoBackends.VLC.equals(backend), () -> selectBackend(menu, VideoBackends.VLC)));

        var platforms = platforms(backend);
        var platformControl = menu.button(platformX, OPTIONS_CONTROL_Y, PLATFORM_WIDTH, CONTROL,
                tr("runtime_platform", "Platform · %s", platformLabel(NativePackageManager.selectedPlatform(backend)).getString()),
                false, false, () -> cyclePlatform(menu, backend, platforms));
        if (platforms.size() > 1) downloadControls.add(platformControl);
        else platformControl.active = false;

        addDownloadControls(menu, right, backend);
        int proxyX = x + PROXY_INSET;
        proxyField = menu.field(proxyX, PROXY_Y, right - proxyX, proxyDraft,
                tr("proxy_hint", "Example: http://127.0.0.1:7890"), 220, value -> {
                    proxyDraft = value;
                    saveDelay = SAVE_DELAY_TICKS;
                });

        if (!VideoPlayerMain.android) {
            String tool = YtDlpManager.TOOL_NAME;
            String platform = NativeDownloadConfig.platformKey();
            int installX = right - 108;
            int pathRight = right;
            int toolY = TOOL_Y + 53;
            if (!sources(tool, platform).isEmpty()) {
                downloadControls.add(menu.button(installX, toolY, 108, CONTROL,
                        VpTexts.tr("button.videoplayer.download", "Download"), false, false,
                        () -> start(tool, CloudVideoDependencies.Action.DOWNLOAD)));
                downloadControls.add(menu.button(installX - 112, toolY, 104, CONTROL,
                        VpTexts.tr("button.videoplayer.copy_link", "Copy link"), false, false,
                        () -> copySource(tool, platform)));
                pathRight = installX - 122;
            }
            ytDlpField = menu.field(left, toolY, pathRight - left, ytDlpDraft,
                    tr("ytdlp_path_hint", "Automatic · or enter an executable path"), 4096, value -> {
                        ytDlpDraft = value;
                        saveDelay = SAVE_DELAY_TICKS;
                    });
        }
    }

    private void addDownloadControls(CloudVideoScreen menu, int right, String backend) {
        String platform = NativePackageManager.selectedPlatform(backend);
        int y = DETAILS_Y + 112;
        int repairX = right - 125;
        var repair = menu.button(repairX, y, 125, CONTROL, tr("repair", "Automatic repair"), false, false,
                () -> start(backend, CloudVideoDependencies.Action.REPAIR));
        var install = menu.button(repairX - 112, y, 104, CONTROL, tr("install_dependencies", "Install"), true, false,
                () -> start(backend, CloudVideoDependencies.Action.DOWNLOAD));
        var copyLink = menu.button(repairX - 224, y, 104, CONTROL, VpTexts.tr("button.videoplayer.copy_link", "Copy link"),
                false, false, () -> copySource(backend, platform));
        if (sources(backend, platform).isEmpty()) {
            install.active = false;
            repair.active = false;
            copyLink.active = false;
        } else {
            downloadControls.add(install);
            downloadControls.add(repair);
            downloadControls.add(copyLink);
        }
    }

    private void layoutAudio(CloudVideoScreen menu, int x, int w) {
        var configured = AudioChannelMode.normalize(VideoPlayerClient.config.audioChannelMode);
        int listX = x + INSET;
        int right = x + w - INSET;
        addChannelChoice(menu, right - 2 * CHANNEL_WIDTH - CHOICE_GAP, CHANNEL_WIDTH, AudioChannelMode.AUTO, configured);
        addChannelChoice(menu, right - CHANNEL_WIDTH, CHANNEL_WIDTH, AudioChannelMode.STEREO, configured);
        if (soundOffset < 0) soundOffset = Math.clamp(selectedAudioMode().ordinal() - AUDIO_ROWS + 1, 0, MAX_AUDIO_OFFSET);

        int buttonWidth = w - 2 * INSET - 12;
        for (int row = 0; row < AUDIO_ROWS; row++) {
            int index = row;
            var control = menu.button(listX, AUDIO_TOP + row * AUDIO_STEP, buttonWidth, AUDIO_STEP - 4,
                    Component.empty(), false, false, () -> selectEffect(index));
            control.leftAlign(14);
            audioControls.add(control);
        }

        previousEffect = menu.button(x + w - INSET - 78, AUDIO_NAV_Y, 34, 28, tr("audio_up", "Previous effect"),
                false, false, () -> scrollEffects(-1)).iconOnly(Icon.UP);
        nextEffect = menu.button(x + w - INSET - 34, AUDIO_NAV_Y, 34, 28, tr("audio_down", "Next effect"),
                false, false, () -> scrollEffects(1)).iconOnly(Icon.DOWN);
        updateAudioOptions();
    }

    private void addChannelChoice(CloudVideoScreen menu, int x, int width, AudioChannelMode option, AudioChannelMode configured) {
        Component title = VpTexts.tr("label.videoplayer.audio_channel_mode." + option.configValue(),
                option == AudioChannelMode.AUTO ? "Auto" : "Stereo");
        downloadControls.add(menu.button(x, OPTIONS_CONTROL_Y, width, CONTROL, title, false, configured == option, () -> {
            if (configured == option) return;
            flush();
            VideoPlayerClient.config.audioChannelMode = option.configValue();
            VideoPlayerClient.saveConfig();
            menu.layout();
        }));
    }

    private static ScreenAudio.Mode selectedAudioMode() {
        return ScreenAudio.Mode.from(VideoPlayerClient.config.cloudVideoAudioMode);
    }

    private static Component audioLabel(ScreenAudio.Mode mode) {
        return tr("audio_" + mode.label(), mode.englishLabel());
    }

    private void selectEffect(int row) {
        ScreenAudio.Mode mode = AUDIO_MODES[soundOffset + row];
        if (mode == selectedAudioMode()) return;
        VideoPlayerClient.config.cloudVideoAudioMode = mode.name();
        VideoPlayerClient.saveConfig();
        updateAudioOptions();
    }

    private void updateAudioOptions() {
        var selected = selectedAudioMode();
        boolean mpv = VideoBackends.MPV.equals(selectedBackend());
        // 保留原有控件和键盘焦点，滚动时只更新可见行。
        for (int row = 0; row < AUDIO_ROWS; row++) {
            var mode = AUDIO_MODES[soundOffset + row];
            var control = audioControls.get(row);
            control.setMessage(audioLabel(mode));
            control.setSelected(mode == selected);
            control.active = !mode.requiresMpv() || mpv;
        }
        previousEffect.active = soundOffset > 0;
        nextEffect.active = soundOffset < MAX_AUDIO_OFFSET;
    }

    boolean scroll(double x, double y, double delta, int bodyX, int bodyWidth) {
        if (page != Page.AUDIO || x < bodyX || x >= bodyX + bodyWidth || y < AUDIO_TOP || y >= BOTTOM) return false;
        return scrollEffects(delta > 0 ? -1 : 1);
    }

    private boolean scrollEffects(int direction) {
        int next = Math.clamp(soundOffset + direction, 0, MAX_AUDIO_OFFSET);
        if (next == soundOffset) return false;
        soundOffset = next;
        updateAudioOptions();
        return true;
    }

    private void scheduleSliderSave() {
        sliderDirty = true;
        saveDelay = SAVE_DELAY_TICKS;
    }

    void tick() {
        if (saveDelay > 0 && --saveDelay == 0) flush();
        updateControls();
    }

    void updateControls() {
        var state = CloudVideoDependencies.state();
        boolean idle = !state.running();
        for (var button : downloadControls) button.active = idle;
        if (proxyField != null) proxyField.setEditable(idle);
        if (ytDlpField != null) {
            ytDlpField.setEditable(idle);
            if (idle && state.ready() && YtDlpManager.TOOL_NAME.equals(state.backend()) && shownToolInstall != state) {
                shownToolInstall = state;
                ytDlpField.setValue(Objects.toString(VideoPlayerClient.config.mpvYtdlPath, ""));
            }
        }

    }

    boolean editing() {
        return proxyField != null && proxyField.isFocused() || ytDlpField != null && ytDlpField.isFocused();
    }

    void draw(GuiGraphicsExtractor graphics, Font font, int x, int width) {
        var saved = saveDelay > 0 ? tr("runtime_saving", "Saving…") : tr("runtime_auto_save", "Saves automatically");
        var saveText = text(saved);
        graphics.text(font, saveText, x + width - font.width(saveText), HEADER_Y, MUTED, false);
        switch (page) {
            case PLAYBACK -> drawPlayback(graphics, font, x, width);
            case AUDIO -> drawAudio(graphics, font, x, width);
            case DANMAKU -> danmaku.draw(graphics, font, x, width);
            case DEPENDENCIES -> drawDependencies(graphics, font, x, width);
        }
    }

    private void drawPlayback(GuiGraphicsExtractor graphics, Font font, int x, int width) {
        int contentWidth = width - 2 * INSET;
        int left = x + INSET;
        card(graphics, x, OPTIONS_Y, width, 104, SIDEBAR);
        label(graphics, font, tr("brightness_scope", "Applies to all screens"), left, OPTIONS_Y + 76,
                CloudVideoPanelGrid.columnWidth(contentWidth, 2, 0), MUTED);
        label(graphics, font, volumeScope, CloudVideoPanelGrid.columnX(left, contentWidth, 2, 1), OPTIONS_Y + 76,
                CloudVideoPanelGrid.columnWidth(contentWidth, 2, 1), MUTED);
        card(graphics, x, 262, width, 93, SIDEBAR);
        label(graphics, font, semibold(tr("video_quality_settings", "Video quality")), left, 288, contentWidth - 394, TEXT);
        label(graphics, font, tr("video_quality_hint", "Preferred quality for this client"), left, 322, contentWidth - 394, MUTED);
        card(graphics, x, PLAYBACK_HUD_Y, width, 54, SIDEBAR);
        label(graphics, font, tr("hide_video_boss_bar", "Hide video boss bar"), left, PLAYBACK_HUD_Y + 27,
                contentWidth - HUD_BUTTON_WIDTH - 16, TEXT);
    }

    private void drawDependencies(GuiGraphicsExtractor graphics, Font font, int x, int width) {
        int left = x + INSET;
        int innerWidth = width - 2 * INSET;
        card(graphics, x, OPTIONS_Y, width, OPTIONS_HEIGHT, SIDEBAR);
        int buttonsWidth = 2 * BACKEND_WIDTH + CHOICE_GAP + BACKEND_GAP + PLATFORM_WIDTH;
        label(graphics, font, semibold(tr("backend_name", "Playback backend")), left,
                OPTIONS_CONTROL_Y + CONTROL / 2, innerWidth - buttonsWidth - 18, TEXT);

        card(graphics, x, DETAILS_Y, width, TOOL_Y - DETAILS_Y - 16, SIDEBAR);
        label(graphics, font, semibold(tr("dependency_settings", "Playback dependencies")), left, DETAILS_Y + 24, innerWidth, TEXT);
        drawProgress(graphics, font, left, innerWidth);
        graphics.fill(left, DETAILS_Y + 157, left + innerWidth, DETAILS_Y + 158, LINE);
        label(graphics, font, tr("proxy_name", "HTTP download proxy"), left, PROXY_Y + CONTROL / 2, PROXY_INSET - INSET - 12, MUTED);

        if (!VideoPlayerMain.android) {
            card(graphics, x, TOOL_Y, width, TOOL_HEIGHT, SIDEBAR);
            label(graphics, font, semibold(tr("ytdlp_executable", "yt-dlp executable")), left, TOOL_Y + 26, innerWidth, TEXT);
        }
    }

    private static Component bossBarLabel(boolean hidden) {
        return hidden ? VpTexts.tr("label.videoplayer.on", "On") : VpTexts.tr("label.videoplayer.off", "Off");
    }

    private void drawAudio(GuiGraphicsExtractor graphics, Font font, int x, int width) {
        int soundLeft = x + INSET;
        int soundRight = x + width - INSET;
        int audioWidth = width - 2 * INSET;
        card(graphics, x, OPTIONS_Y, width, OPTIONS_HEIGHT, SIDEBAR);
        boolean pending = AudioChannelMode.normalize(VideoPlayerClient.config.audioChannelMode) != VideoPlayerClient.activeAudioChannelMode();
        int channelTitleY = OPTIONS_CONTROL_Y + CONTROL / 2;
        int labelWidth = audioWidth - 2 * CHANNEL_WIDTH - CHOICE_GAP - 16;
        label(graphics, font, semibold(tr("audio_channel_title", "Audio output")), soundLeft,
                pending ? channelTitleY - 11 : channelTitleY, labelWidth, TEXT);
        if (pending) {
            label(graphics, font, tr("audio_channel_pending", "Applies after restart"), soundLeft, channelTitleY + 12, labelWidth, ACCENT);
        }

        card(graphics, x, DETAILS_Y, width, BOTTOM - DETAILS_Y, SIDEBAR);
        int hintWidth = 0;
        if (!VideoBackends.MPV.equals(selectedBackend())) {
            var hint = text(tr("audio_requires_mpv", "Filters require MPV"));
            hintWidth = font.width(hint) + 8;
            graphics.text(font, hint, soundRight - font.width(hint), DETAILS_Y + 24, MUTED, false);
        }
        label(graphics, font, semibold(tr("audio_effects", "Sound effects")), soundLeft, DETAILS_Y + 24, audioWidth - hintWidth, TEXT);
        var selected = selectedAudioMode();
        var mode = selected == ScreenAudio.Mode.SCREEN ? tr("audio_from_screen", "3D from the screen") : audioLabel(selected);
        label(graphics, font, tr("audio_selected", "Selected · %s", mode.getString()),
                soundLeft, DETAILS_Y + 46, audioWidth, MUTED);
        graphics.fill(soundLeft, AUDIO_TOP - 9, soundRight, AUDIO_TOP - 8, LINE);
        scrollbar(graphics, soundRight - 4, AUDIO_TOP, AUDIO_ROWS * AUDIO_STEP - 4, AUDIO_MODES.length, AUDIO_ROWS, soundOffset);
        label(graphics, font, tr("audio_range", "%s–%s / %s", soundOffset + 1, soundOffset + AUDIO_ROWS, AUDIO_MODES.length),
                soundLeft, AUDIO_NAV_Y + 14, audioWidth - 86, MUTED);
    }

    private static void drawProgress(GuiGraphicsExtractor graphics, Font font, int left, int width) {
        var state = CloudVideoDependencies.state();
        var progress = state.progress();
        Component status = state.backend().isEmpty() ? VpTexts.text(state.message())
                : tr("runtime_status", "%s · %s", backendName(state.backend()), VpTexts.text(state.message()).getString());
        card(graphics, left, DETAILS_Y + 40, width, 63, BASE);
        int inset = 12;
        int innerX = left + inset;
        int innerWidth = width - 2 * inset;
        if (!state.running()) {
            var lines = wrap(font, status, innerWidth, 2);
            int y = DETAILS_Y + 72 - (lines.size() - 1) * 10;
            for (var line : lines) {
                graphics.text(font, line, innerX, y, state.ready() ? ACCENT : MUTED, false);
                y += 20;
            }
            return;
        }

        label(graphics, font, status, innerX, DETAILS_Y + 56, innerWidth, TEXT);
        int y = DETAILS_Y + 91;
        rounded(graphics, innerX, y, innerWidth, 5, LINE);
        boolean transferring = progress != null && progress.message().key().equals("message.videoplayer.native.downloading");
        Component measure = Component.empty();
        if (transferring && progress.totalBytes() > 0) {
            double ratio = Math.clamp((double) progress.bytesRead() / progress.totalBytes(), 0, 1);
            int filled = (int) Math.round(innerWidth * ratio);
            rounded(graphics, innerX, y, filled, 5, ACCENT);
            measure = tr("runtime_progress", "%s / %s · %s%%",
                    size(progress.bytesRead()), size(progress.totalBytes()), (int) (ratio * 100));
        } else {
            int segment = innerWidth / 5;
            int travel = innerWidth - segment;
            long step = Math.floorMod(System.nanoTime() / 4_000_000L, 2L * travel);
            int offset = (int) Math.min(step, 2L * travel - step);
            rounded(graphics, innerX + offset, y, segment, 5, ACCENT);
            if (transferring) measure = Component.literal(size(progress.bytesRead()));
        }
        var value = text(measure);
        int valueWidth = font.width(value);
        int detailY = DETAILS_Y + 76;
        graphics.text(font, value, innerX + innerWidth - valueWidth, detailY, MUTED, false);
        if (progress != null && !progress.sourceName().isBlank()) {
            label(graphics, font, tr("runtime_source", "Source %s/%s · %s",
                    progress.sourceIndex(), progress.sourceCount(), progress.sourceName()), innerX, detailY, innerWidth - valueWidth - 10, MUTED);
        }
    }

    private static String size(long bytes) {
        boolean kibibytes = bytes < 1024 * 1024;
        long tenths = Math.round(bytes * 10.0 / (kibibytes ? 1024 : 1024 * 1024));
        return tenths / 10 + "." + tenths % 10 + (kibibytes ? " KiB" : " MiB");
    }

    private void start(String backend, CloudVideoDependencies.Action action) {
        flush();
        CloudVideoDependencies.start(backend, action);
        updateControls();
    }

    void flush() {
        saveDelay = 0;
        var config = VideoPlayerClient.config;
        String previousProxy = config.nativeDownloadProxy;
        String previousPath = config.mpvYtdlPath;
        String proxy = proxyDraft == null ? previousProxy : proxyDraft.strip();
        String ytdlp = ytDlpDraft == null ? previousPath : ytDlpDraft.strip();
        if (ytdlp != null && YtDlpManager.isCurrentManagedExecutable(ytdlp)) ytdlp = "";
        boolean changed = !Objects.equals(proxy, previousProxy) || !Objects.equals(ytdlp, previousPath);
        if (!changed && !sliderDirty) return;
        config.nativeDownloadProxy = proxy;
        config.mpvYtdlPath = ytdlp;
        try {
            if (sliderDirty) com.github.squi2rel.vp.video.ScreenVolumeCache.flush();
            VideoPlayerClient.saveConfig();
            sliderDirty = false;
        } catch (RuntimeException error) {
            config.nativeDownloadProxy = previousProxy;
            config.mpvYtdlPath = previousPath;
            VideoPlayerClient.applyNativePlatformConfig();
            VideoPlayerMain.LOGGER.warn("Could not save CloudVideo playback settings", error);
            CloudVideoDependencies.inform(VpTranslation.of("cloudvideo.runtime_save_failed", "Could not save playback settings"));
        }
    }

    private static String selectedBackend() {
        return VideoPlayerMain.android ? VideoBackends.VLC : VideoBackends.normalize(VideoPlayerClient.config.videoBackend);
    }

    private static String backendName(String backend) {
        return YtDlpManager.TOOL_NAME.equals(backend) ? backend : backend.toUpperCase(Locale.ROOT);
    }

    private void selectBackend(CloudVideoScreen menu, String backend) {
        flush();
        VideoPlayerClient.config.videoBackend = backend;
        VideoPlayerClient.saveConfig();
        CloudVideoDependencies.inform(VpTranslation.of("message.videoplayer.backend_set",
                "Playback backend set to %s. Only newly started videos are affected.", backendName(backend)));
        menu.layout();
    }

    private static List<String> platforms(String backend) {
        var config = VideoPlayerClient.nativeDownloadConfig();
        String selected = NativePackageManager.selectedPlatform(backend);
        return config.platformsForCurrentOs().stream()
                .filter(platform -> selected.equals(platform) || !config.sources(backend, platform).isEmpty())
                .toList();
    }

    private static Component platformLabel(String platform) {
        String arch = NativeDownloadConfig.archFromPlatform(platform);
        if (arch.isBlank()) return Component.literal(platform);
        return platform.equals(NativePackageManager.platformKey())
                ? VpTexts.tr("label.videoplayer.platform_recommended", "%s Recommended", arch)
                : Component.literal(arch);
    }

    private void cyclePlatform(CloudVideoScreen menu, String backend, List<String> platforms) {
        flush();
        String previous = NativePackageManager.selectedPlatform(backend);
        int index = platforms.indexOf(previous);
        String next = platforms.get((index + 1) % platforms.size());
        if (VideoBackends.MPV.equals(backend)) VideoPlayerClient.config.nativeMpvPlatform = next;
        else VideoPlayerClient.config.nativeVlcPlatform = next;
        VideoPlayerClient.saveConfig();
        CloudVideoDependencies.inform(VpTranslation.of("message.videoplayer.native.platform_restart_required",
                "%s platform saved as %s. Restart Minecraft to use it.", backendName(backend), platformLabel(next).getString()));
        menu.layout();
    }

    private static List<NativeDownloadConfig.DownloadSource> sources(String backend, String platform) {
        NativeDownloadConfig config = VideoPlayerClient.nativeDownloadConfig();
        return YtDlpManager.TOOL_NAME.equals(backend) ? config.tool(backend).sources(platform) : config.sources(backend, platform);
    }

    private void copySource(String backend, String platform) {
        var sources = sources(backend, platform);
        if (sources.isEmpty()) return;
        String key = backend + ":" + platform;
        int index = Math.floorMod(sourceIndexes.getOrDefault(key, 0), sources.size());
        Minecraft.getInstance().keyboardHandler.setClipboard(sources.get(index).url);
        sourceIndexes.put(key, (index + 1) % sources.size());
        CloudVideoDependencies.inform(VpTranslation.of("message.videoplayer.native.link_copied", "Download link copied"));
    }

    private enum Page {
        PLAYBACK("settings_playback", "Playback"),
        AUDIO("settings_audio", "Sound"),
        DANMAKU("settings_danmaku", "Danmaku settings"),
        DEPENDENCIES("settings_dependencies_repair", "Dependencies & repair");

        private final String key;
        private final String fallback;

        Page(String key, String fallback) {
            this.key = key;
            this.fallback = fallback;
        }

        Component title() {
            return tr(key, fallback);
        }
    }
}
