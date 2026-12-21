package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.danmaku.ClientDanmakuController;
import com.github.squi2rel.vp.i18n.VpTexts;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoPanelGrid.*;

final class CloudVideoDanmakuSettings {
    private static final int TOP = 146;
    private static final int FILTER_HEIGHT = 138;
    private static final int DISPLAY_TOP = TOP + FILTER_HEIGHT + 16;
    private static final int FIRST_ROW = 48;
    private static final int ROW_STEP = 40;
    private static final int[] RANGE_OPTIONS = {25, 50, 75, 100};
    private static final String[] SPEED = {"slowest", "slow", "medium", "fast", "fastest"};
    private static final String[] SPEED_LABELS = {"Slowest", "Slow", "Medium", "Fast", "Fastest"};
    private static final String[] DENSITY = {"normal", "more", "overlap"};
    private static final String[] DENSITY_LABELS = {"Normal", "More", "Overlap"};

    void layout(CloudVideoScreen menu, int x, int width, Runnable save) {
        var config = VideoPlayerClient.config;
        int left = x + INSET;
        int inner = width - 2 * INSET;
        int right = left + inner - OPTIONS_WIDTH;
        toggle(menu, right, TOP + FIRST_ROW, columnWidth(OPTIONS_WIDTH, 3, 0), null,
                ClientDanmakuController::isGlobalEnabled, value -> {
                    ClientDanmakuController.toggleGlobal();
                    config.danmakuDefaultEnabled = value;
                });
        int row = TOP + FIRST_ROW + ROW_STEP;
        toggle(menu, columnX(right, OPTIONS_WIDTH, 3, 0), row, columnWidth(OPTIONS_WIDTH, 3, 0),
                text("block_rolling", "Block rolling"), () -> config.danmakuBlockRolling, value -> config.danmakuBlockRolling = value);
        toggle(menu, columnX(right, OPTIONS_WIDTH, 3, 1), row, columnWidth(OPTIONS_WIDTH, 3, 1),
                text("block_fixed", "Block fixed"), () -> config.danmakuBlockFixed, value -> config.danmakuBlockFixed = value);
        toggle(menu, columnX(right, OPTIONS_WIDTH, 3, 2), row, columnWidth(OPTIONS_WIDTH, 3, 2),
                text("block_colored", "Block colored"), () -> config.danmakuBlockColored, value -> config.danmakuBlockColored = value);

        row = DISPLAY_TOP + FIRST_ROW;
        Component[] ranges = new Component[RANGE_OPTIONS.length];
        int rangeIndex = 1;
        for (int i = 0; i < ranges.length; i++) {
            ranges[i] = Component.literal(RANGE_OPTIONS[i] + "%");
            if (RANGE_OPTIONS[i] == config.danmakuRollingRangePercent) rangeIndex = i;
        }
        choices(menu, right, row, ranges, rangeIndex, value -> config.danmakuRollingRangePercent = RANGE_OPTIONS[value]);
        row += ROW_STEP;
        if (showDensity()) {
            choices(menu, right, row, labels("danmaku_density.", DENSITY, DENSITY_LABELS),
                    config.danmakuDensityPreset, value -> config.danmakuDensityPreset = value);
            row += ROW_STEP;
        }
        choices(menu, right, row, labels("danmaku_speed.", SPEED, SPEED_LABELS),
                config.danmakuSpeedPreset, value -> config.danmakuSpeedPreset = value);
        row += ROW_STEP;
        int opacity = Math.clamp(config.danmakuOpacity, 20, 100);
        slider(menu, right, row, Math.round((opacity - 20) * 1.25f), value ->
                config.danmakuOpacity = 20 + Math.round(value * 0.8f),
                value -> VpTexts.tr("label.videoplayer.opacity_percent", "Opacity: %s%%", 20 + Math.round(value * 0.8f)), save);
        row += ROW_STEP;
        int scale = Math.clamp(config.danmakuScalePercent, 50, 170);
        slider(menu, right, row, Math.round((scale - 50) * 100f / 120f), value ->
                config.danmakuScalePercent = 50 + Math.round(value * 1.2f),
                value -> VpTexts.tr("label.videoplayer.font_size_percent", "Font size: %s%%", 50 + Math.round(value * 1.2f)), save);
        toggle(menu, right, row + ROW_STEP, columnWidth(OPTIONS_WIDTH, 3, 0), null,
                () -> config.danmakuBottomGuard, value -> config.danmakuBottomGuard = value);
    }

    void draw(GuiGraphicsExtractor graphics, Font font, int x, int width) {
        boolean density = showDensity();
        section(graphics, font, CloudVideoScreen.tr("danmaku_filter", "Filters"), x, TOP, width, FILTER_HEIGHT);
        section(graphics, font, text("display", "Display"), x, DISPLAY_TOP, width,
                FIRST_ROW + ROW_STEP * (density ? 6 : 5) + 10);
        int left = x + INSET;
        int labelWidth = width - 2 * INSET - OPTIONS_WIDTH - GAP;
        settingLabel(graphics, font, text("danmaku", "Danmaku"), left, TOP + FIRST_ROW, labelWidth);
        settingLabel(graphics, font, CloudVideoScreen.tr("danmaku_block_types", "Hide danmaku types"), left, TOP + FIRST_ROW + ROW_STEP, labelWidth);
        int row = DISPLAY_TOP + FIRST_ROW;
        settingLabel(graphics, font, text("display_range", "Display range"), left, row, labelWidth);
        row += ROW_STEP;
        if (density) {
            settingLabel(graphics, font, text("danmaku_density", "Density"), left, row, labelWidth);
            row += ROW_STEP;
        }
        settingLabel(graphics, font, text("rolling_speed", "Rolling speed"), left, row, labelWidth);
        settingLabel(graphics, font, text("opacity", "Opacity"), left, row + ROW_STEP, labelWidth);
        settingLabel(graphics, font, text("font_size", "Font size"), left, row + 2 * ROW_STEP, labelWidth);
        settingLabel(graphics, font, text("bottom_guard", "Bottom guard"), left, row + 3 * ROW_STEP, labelWidth);
    }

    private static boolean showDensity() {
        return VideoPlayerClient.config.danmakuRollingRangePercent == 100;
    }

    private static Component text(String key, String fallback) {
        return VpTexts.tr("label.videoplayer." + key, fallback);
    }

    private static Component[] labels(String prefix, String[] keys, String[] fallbacks) {
        Component[] labels = new Component[keys.length];
        for (int i = 0; i < keys.length; i++) labels[i] = text(prefix + keys[i], fallbacks[i]);
        return labels;
    }

    private static void choices(CloudVideoScreen menu, int x, int y, Component[] labels, int selected, IntConsumer setter) {
        for (int i = 0; i < labels.length; i++) {
            int choice = i;
            menu.button(columnX(x, OPTIONS_WIDTH, labels.length, i), y, columnWidth(OPTIONS_WIDTH, labels.length, i),
                    CONTROL_HEIGHT, labels[i], false, i == selected, () -> {
                        setter.accept(choice);
                        VideoPlayerClient.saveConfig();
                        menu.layout();
                    });
        }
    }

    private static void toggle(CloudVideoScreen menu, int x, int y, int width, Component label,
                               BooleanSupplier getter, Consumer<Boolean> setter) {
        boolean enabled = getter.getAsBoolean();
        Component state = enabled ? text("on", "On") : text("off", "Off");
        Component caption = label == null ? state : label.copy().append(" · ").append(state);
        menu.button(x, y, width, CONTROL_HEIGHT, caption, false, enabled, () -> {
            setter.accept(!enabled);
            VideoPlayerClient.saveConfig();
            menu.layout();
        });
    }

    private static void slider(CloudVideoScreen menu, int x, int y, int value, IntConsumer preview,
                               VpSliderWidget.TextFormatter formatter, Runnable save) {
        menu.addPanelWidget(new VpSliderWidget(x, y, OPTIONS_WIDTH, CONTROL_HEIGHT, "", value,
                next -> {
                    preview.accept(next);
                    save.run();
                }, ignored -> {}, formatter, CloudVideoSkin.panelTheme()));
    }
}
