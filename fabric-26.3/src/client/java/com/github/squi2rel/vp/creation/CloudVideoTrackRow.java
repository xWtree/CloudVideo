package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Video;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoTrackRow extends CloudVideoButton {
    static final int HEIGHT = 32;
    static final int TITLE_X = 45;
    static final int ARTIST_X = 474;
    static final int DURATION_MARGIN = 18;

    private final Component title;
    private final Component artist;
    private final Component duration;
    private final int accent;

    CloudVideoTrackRow(int x, int y, int width, Video track, int accent, boolean selected, Runnable select) {
        super(x, y, width, HEIGHT - 2, Component.literal(track.title()), false, selected, select);
        var font = Minecraft.getInstance().font;
        title = fit(font, selected ? semibold(getMessage()) : getMessage(), ARTIST_X - TITLE_X - 18);
        artist = fit(font, Component.literal(track.author()), width - ARTIST_X - 102);
        duration = text(Component.literal(track.duration()));
        this.accent = accent;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        int center = y + getHeight() / 2;
        if (selected || isHovered() || isFocused()) {
            rounded(graphics, x, y, getWidth(), getHeight(), selected ? FOCUS : CARD);
        }
        musicIcon(graphics, x + 15, center - 8, 16, selected ? accent : MUTED);
        var font = Minecraft.getInstance().font;
        graphics.text(font, title, x + TITLE_X, center, TEXT, false);
        graphics.text(font, artist, x + ARTIST_X, center, MUTED, false);
        graphics.text(font, duration, x + getWidth() - DURATION_MARGIN - font.width(duration), center, MUTED, false);
    }
}
