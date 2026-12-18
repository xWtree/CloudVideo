package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Episode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoEpisodeButton extends CloudVideoButton {
    private final Component number;
    private final Component title;

    CloudVideoEpisodeButton(int x, int y, int width, int height, Episode episode, boolean selected, Runnable action) {
        super(x, y, width, height, Component.literal(episode.number() + "  " + episode.title()), false, selected, action);
        number = semibold(Component.literal(episode.number()));
        title = fit(Minecraft.getInstance().font, Component.literal(episode.title()), width - 18);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        boolean highlighted = selected || isHovered() || isFocused();
        card(graphics, x, y, getWidth(), getHeight(), highlighted ? FOCUS : SIDEBAR, selected ? ACCENT : LINE);
        var font = Minecraft.getInstance().font;
        label(graphics, font, number, x + 9, y + 14, getWidth() - 18, selected ? ACCENT : TEXT);
        graphics.text(font, title, x + 9, y + 34, selected ? TEXT : MUTED, false);
    }
}
