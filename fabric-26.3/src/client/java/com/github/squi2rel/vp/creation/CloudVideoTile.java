package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Video;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.List;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoTile extends CloudVideoButton {
    private final CloudVideoCovers covers;
    private final Video video;
    private final List<Component> title;

    CloudVideoTile(int x, int y, int width, int height, Video video, CloudVideoCovers covers, boolean selected, Runnable select) {
        super(x, y, width, height, Component.literal(video.title()), false, selected, select);
        this.video = video;
        this.covers = covers;
        title = wrap(Minecraft.getInstance().font, semibold(getMessage()), width - 14, 2);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        card(graphics, x, y, getWidth(), getHeight(), controlBackground(BASE, selected, isHovered() || isFocused()), selected ? ACCENT : LINE);
        poster(graphics, covers.texture(video, false), x + 5, y + 5, getWidth() - 10, 102);
        var font = Minecraft.getInstance().font;
        durationBadge(graphics, font, video.duration(), x + getWidth() - 10, y + 102);
        for (int i = 0; i < title.size(); i++) {
            graphics.text(font, title.get(i), x + 7, y + 120 + i * 17, TEXT, false);
        }
    }
}
