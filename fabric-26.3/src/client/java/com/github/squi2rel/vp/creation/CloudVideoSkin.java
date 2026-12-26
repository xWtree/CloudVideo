package com.github.squi2rel.vp.creation;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;

final class CloudVideoSkin {
    static final int BASE = 0xFF18191C;
    static final int SIDEBAR = 0xFF202125;
    static final int LINE = 0xFF34363D;
    static final int CARD = 0xFF24262B;
    static final int HOVER = 0xFF292E38;
    static final int FOCUS = 0xFF303748;
    static final int TEXT = 0xFFF3F5FA;
    static final int MUTED = 0xFFADB6C9;
    static final int DISABLED = 0xFF8994A8;
    static final int ACCENT = 0xFFBED0FF;
    static final int ON_ACCENT = 0xFF182745;
    static final int SUCCESS = 0xFF91D8B1;
    static final int ERROR = 0xFFFFADB0;
    static final int OVERLAY = VpUiRenderer.withAlpha(BASE, 0xB0);
    private static final int MEDIA_LABEL_BACKGROUND = VpUiRenderer.withAlpha(BASE, 0xDE);
    private static final VpUiTheme PANEL_THEME = new VpUiTheme(BASE, LINE, CARD, FOCUS, LINE, SIDEBAR, LINE, TEXT, MUTED,
            ACCENT, ACCENT, SUCCESS, ERROR, false);
    private static final FontDescription.Resource REGULAR = new FontDescription.Resource(id("ui"));
    private static final FontDescription.Resource SEMIBOLD = new FontDescription.Resource(id("ui_semibold"));
    private static final Identifier WHITE = id("textures/gui/mask.png");
    private static final RenderPipeline CONTROL = corners("control", 0.24f, 0, 15);
    private static final RenderPipeline CARD_SHAPE = corners("card", 0.066f, 0, 15);
    private static final RenderPipeline POSTER = corners("poster", 0.061f, 0, 15);
    private static final RenderPipeline FEATURE_POSTER = corners("feature_poster", 0.066f, 0, 5);
    private static final RenderPipeline ROUND_LABEL = corners("record_label", 0.5f, 0, 15);
    private static final RenderPipeline RECORD = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/record"))
                    .withFragmentShader(id("core/record")).build());
    private static final RenderPipeline WINDOW = corners("window", 0.019f, 1, 15);
    private static final RenderPipeline WINDOW_HEADER = corners("window_header", 0.018f, 1, 3);
    private static final RenderPipeline WINDOW_SIDEBAR = corners("window_sidebar", 0.029f, 2, 4);
    private static final RenderPipeline PREVIEW_BACKDROP = RenderPipelines.register(
            cornerPipeline("preview_backdrop", 0.068f, 0, 15)
                    .withShaderDefine("PREVIEW_RED", ((FOCUS >>> 16) & 255) / 255f)
                    .withShaderDefine("PREVIEW_GREEN", ((FOCUS >>> 8) & 255) / 255f)
                    .withShaderDefine("PREVIEW_BLUE", (FOCUS & 255) / 255f)
                    .build());
    private static final RenderPipeline PLAY_ICON = icon("play", 0);
    private static final RenderPipeline SEARCH_ICON = icon("search", 1);
    private static final RenderPipeline CLOSE_ICON = icon("close", 2);
    private static final RenderPipeline ARROW_ICON = icon("arrow", 3);
    private static final RenderPipeline MUSIC_ICON = icon("music", 4);
    private static final RenderPipeline DOWN_ICON = icon("down", 5);
    private static final RenderPipeline SCREEN_ICON = icon("screen", 6);
    private static final RenderPipeline QUEUE_ICON = icon("queue", 7);
    private static final RenderPipeline FOLDER_ICON = icon("folder", 8);
    private static final RenderPipeline EDIT_ICON = icon("edit", 9);
    private static final RenderPipeline SETTINGS_ICON = icon("settings", 10);
    private static final RenderPipeline SKIP_ICON = icon("skip", 11);
    private static final RenderPipeline BOOKMARK_ICON = icon("bookmark", 12);

    enum Icon {
        CLOSE(CLOSE_ICON, false), PREVIOUS(ARROW_ICON, true), NEXT(ARROW_ICON, false),
        SCREEN(SCREEN_ICON, false), PLAY(PLAY_ICON, false), MUSIC(MUSIC_ICON, false),
        QUEUE(QUEUE_ICON, false), FOLDER(FOLDER_ICON, false), EDIT(EDIT_ICON, false),
        SETTINGS(SETTINGS_ICON, false), SKIP(SKIP_ICON, false), BOOKMARK(BOOKMARK_ICON, false),
        DOWN(DOWN_ICON, false), UP(DOWN_ICON, false, true);

        private final RenderPipeline pipeline;
        private final boolean flipX;
        private final boolean flipY;

        Icon(RenderPipeline pipeline, boolean flipX) {
            this(pipeline, flipX, false);
        }

        Icon(RenderPipeline pipeline, boolean flipX, boolean flipY) {
            this.pipeline = pipeline;
            this.flipX = flipX;
            this.flipY = flipY;
        }

        void draw(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
            graphics.blit(pipeline, WHITE, x, y, flipX ? 1 : 0, flipY ? 1 : 0, size, size,
                    flipX ? -1 : 1, flipY ? -1 : 1, 1, 1, color);
        }
    }

    private CloudVideoSkin() {}

    static VpUiTheme panelTheme() {
        return PANEL_THEME;
    }

    static int controlBackground(int base, boolean selected, boolean hovered) {
        return selected ? FOCUS : hovered ? HOVER : base;
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("cloudvideo", path);
    }

    private static RenderPipeline corners(String name, float radius, int axis, int mask) {
        return RenderPipelines.register(cornerPipeline(name, radius, axis, mask).build());
    }

    private static RenderPipeline.Builder cornerPipeline(String name, float radius, int axis, int mask) {
        return RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(id("pipeline/" + name)).withFragmentShader(id("core/rounded"))
                .withShaderDefine("CORNER_RADIUS", radius)
                .withShaderDefine("RADIUS_AXIS", axis)
                .withShaderDefine("CORNER_MASK", mask);
    }

    private static RenderPipeline icon(String name, int kind) {
        return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(id("pipeline/" + name)).withFragmentShader(id("core/icon"))
                .withShaderDefine("ICON_KIND", kind).build());
    }

    static MutableComponent text(Component text) {
        return SEMIBOLD.equals(text.getStyle().getFont()) ? text.copy()
                : text.copy().withStyle(style -> style.withFont(REGULAR));
    }

    static MutableComponent semibold(Component text) {
        return text.copy().withStyle(Style.EMPTY.withFont(SEMIBOLD));
    }

    static void triangle(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
        shape(graphics, PLAY_ICON, x, y, size, size, color);
    }

    static void searchIcon(GuiGraphicsExtractor graphics, int x, int y) {
        shape(graphics, SEARCH_ICON, x, y, 15, 15, MUTED);
    }

    static void dropdownIcon(GuiGraphicsExtractor graphics, int x, int y, boolean open, int color) {
        graphics.blit(DOWN_ICON, WHITE, x, y, 0, open ? 1 : 0, 14, 14, 1, open ? -1 : 1, 1, 1, color);
    }

    static void musicIcon(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
        shape(graphics, MUSIC_ICON, x, y, size, size, color);
    }

    static void durationBadge(GuiGraphicsExtractor graphics, Font font, String duration, int right, int bottom) {
        if (duration.isBlank()) return;
        var caption = text(Component.literal(duration));
        int x = right - font.width(caption) - 12;
        int y = bottom - 18;
        rounded(graphics, x, y, right - x, 18, MEDIA_LABEL_BACKGROUND);
        graphics.text(font, caption, x + 6, y + 9, TEXT, false);
    }

    static void card(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background) {
        card(graphics, x, y, width, height, background, LINE);
    }

    static void card(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background, int border) {
        bordered(graphics, CARD_SHAPE, x, y, width, height, background, border);
    }

    static void field(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background, int border) {
        bordered(graphics, CONTROL, x, y, width, height, background, border);
    }

    static void shell(GuiGraphicsExtractor graphics, int width, int height, int headerHeight, int sidebarWidth) {
        bordered(graphics, WINDOW, 0, 0, width, height, BASE, LINE);
        shape(graphics, WINDOW_HEADER, 1, 1, width - 2, headerHeight - 1, SIDEBAR);
        shape(graphics, WINDOW_SIDEBAR, 1, headerHeight, sidebarWidth - 1, height - headerHeight - 1, SIDEBAR);
    }

    private static void bordered(GuiGraphicsExtractor graphics, RenderPipeline pipeline, int x, int y, int width, int height,
                                 int background, int border) {
        shape(graphics, pipeline, x, y, width, height, border);
        shape(graphics, pipeline, x + 1, y + 1, width - 2, height - 2, background);
    }

    static void rounded(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        shape(graphics, CONTROL, x, y, width, height, color);
    }

    static void previewBackdrop(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        shape(graphics, PREVIEW_BACKDROP, x, y, width, height, BASE);
    }

    private static void shape(GuiGraphicsExtractor graphics, RenderPipeline pipeline, int x, int y, int width, int height, int color) {
        if (width > 0 && height > 0) graphics.blit(pipeline, WHITE, x, y, 0, 0, width, height, 1, 1, 1, 1, color);
    }

    static void poster(GuiGraphicsExtractor graphics, Identifier cover, int x, int y, int width, int height) {
        poster(graphics, POSTER, cover, x, y, width, height);
    }

    static void videoThumbnail(GuiGraphicsExtractor graphics, Identifier cover, int x, int y, int width, int height) {
        if (cover == null) {
            previewBackdrop(graphics, x, y, width, height);
            return;
        }
        // 列表里等比居中裁剪，详情页使用完整宽屏封面。
        int visible = Math.min(202, Math.round(360f * height / width));
        graphics.blit(POSTER, cover, x, y, 0, (202 - visible) / 2f, width, height,
                360, visible, 360, 202, 0xFFFFFFFF);
    }

    static void featuredPoster(GuiGraphicsExtractor graphics, Identifier cover, int x, int y, int width, int height) {
        poster(graphics, FEATURE_POSTER, cover, x, y, width, height);
    }

    static void vinyl(GuiGraphicsExtractor graphics, int x, int y, int size, Identifier cover) {
        shape(graphics, RECORD, x, y, size, size, 0xFFFFFFFF);
        int labelSize = size * 4 / 9;
        int inset = (size - labelSize) / 2;
        if (cover == null) {
            shape(graphics, ROUND_LABEL, x + inset, y + inset, labelSize, labelSize, ACCENT);
            int iconSize = labelSize / 2;
            int iconInset = (size - iconSize) / 2;
            musicIcon(graphics, x + iconInset, y + iconInset, iconSize, ON_ACCENT);
        } else {
            poster(graphics, ROUND_LABEL, cover, x + inset, y + inset, labelSize, labelSize);
            shape(graphics, ROUND_LABEL, x + size / 2 - 2, y + size / 2 - 2, 4, 4, BASE);
        }
    }

    private static void poster(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier cover,
                               int x, int y, int width, int height) {
        if (cover == null) {
            shape(graphics, pipeline, x, y, width, height, CARD);
            return;
        }
        graphics.blit(pipeline, cover, x, y, 0, 0, width, height, 1, 1, 1, 1, 0xFFFFFFFF);
    }

    static void image(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int width, int height,
                      boolean flipX, boolean flipY) {
        graphics.blit(POSTER, texture, x, y, flipX ? 1 : 0, flipY ? 1 : 0, width, height,
                flipX ? -1 : 1, flipY ? -1 : 1, 1, 1, 0xFFFFFFFF);
    }

    static Component fit(Font font, Component caption, int width) {
        Component styled = text(caption);
        if (font.width(styled) <= width) return styled;
        Component ellipsis = Component.literal("…").withStyle(styled.getStyle());
        int remaining = Math.max(0, width - font.width(ellipsis));
        FormattedText clipped = font.substrByWidth(styled, remaining);
        return Component.literal(clipped.getString()).append(ellipsis).withStyle(styled.getStyle());
    }

    static List<Component> wrap(Font font, Component caption, int width, int maxLines) {
        Component styled = text(caption);
        Style style = styled.getStyle();
        var lines = font.splitIgnoringLanguage(styled, width);
        var result = new ArrayList<Component>(Math.min(lines.size(), maxLines));
        for (int i = 0; i < Math.min(lines.size(), maxLines); i++) {
            if (i == maxLines - 1 && lines.size() > maxLines) {
                Component ellipsis = Component.literal("…").withStyle(style);
                var clipped = font.substrByWidth(lines.get(i), Math.max(0, width - font.width(ellipsis)));
                result.add(Component.literal(clipped.getString()).append(ellipsis).withStyle(style));
            } else {
                result.add(Component.literal(lines.get(i).getString()).withStyle(style));
            }
        }
        return result;
    }

    static void label(GuiGraphicsExtractor graphics, Font font, Component caption, int x, int y, int width, int color) {
        if (width > 0) graphics.text(font, fit(font, caption, width), x, y, color, false);
    }

    static void scrollbar(GuiGraphicsExtractor graphics, int x, int y, int height, int count, int visible, int offset) {
        if (count <= visible || visible == 0 || height <= 0) return;
        int thumb = Math.min(height, Math.max(22, height * visible / count));
        int thumbY = y + (height - thumb) * offset / (count - visible);
        rounded(graphics, x, y, 4, height, LINE);
        rounded(graphics, x, thumbY, 4, thumb, MUTED);
    }

    static Component clippedLabel(Font font, Component caption, int width) {
        return font.width(text(caption)) > width ? caption : null;
    }

    static void listTooltip(GuiGraphicsExtractor graphics, Font font, Component caption, int mouseX, int mouseY,
                            int right, int bottom) {
        int padding = 12;
        var lines = wrap(font, caption, 380, 5);
        int width = lines.stream().mapToInt(font::width).max().orElse(0) + 2 * padding;
        int height = lines.size() * 22 + padding;
        int x = Math.min(mouseX + 14, right - width - 8);
        int y = mouseY + 20;
        if (y + height + 8 > bottom) y = mouseY - height - 8;
        card(graphics, x, y, width, height, CARD);
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), x + padding, y + 17 + i * 22, TEXT, false);
        }
    }
}
