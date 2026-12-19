package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Author;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoAuthorButton extends CloudVideoButton {
    private final Author author;
    private final CloudVideoCovers covers;

    CloudVideoAuthorButton(int x, int y, int width, Author author, CloudVideoCovers covers, Runnable action) {
        super(x, y, width, 61, Component.literal(author.name()), false, false, action);
        this.author = author;
        this.covers = covers;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        int width = getWidth();
        boolean highlighted = isHovered() || isFocused();
        card(graphics, x, y, width, getHeight(), controlBackground(SIDEBAR, false, highlighted), highlighted ? ACCENT : LINE);
        poster(graphics, covers.texture(author.avatar()), x + 10, y + 9, 43, 43);
        var font = Minecraft.getInstance().font;
        label(graphics, font, semibold(getMessage()), x + 66, y + 19, width - 245, TEXT);
        label(graphics, font, Component.literal("UID " + author.id()), x + 66, y + 42, width - 245, MUTED);
        label(graphics, font, VpTexts.tr("cloudvideo.open_author", "View videos"), x + width - 146, y + 30, 114, ACCENT);
        Icon.NEXT.draw(graphics, x + width - 28, y + 23, 14, ACCENT);
    }
}
