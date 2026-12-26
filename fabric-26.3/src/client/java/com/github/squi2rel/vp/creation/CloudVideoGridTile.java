package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Video;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoGridTile extends CloudVideoListItem {
    static final int HEIGHT = 168;
    private static final int POSTER_HEIGHT = 101;
    private static final float TITLE_SCALE = .88f;
    private static final float META_SCALE = .78f;
    private final CloudVideoCovers covers;
    private final Video video;
    private final List<Component> title;
    private final Component author;
    private final Component tooltip;

    CloudVideoGridTile(int x, int y, int width, Video video, CloudVideoCovers covers, Runnable open) {
        super(x, y, width, HEIGHT, Component.literal(video.title()), false, open);
        this.video = video;
        this.covers = covers;
        var font = Minecraft.getInstance().font;
        int titleWidth = (int) ((width - 20) / TITLE_SCALE);
        title = wrap(font, semibold(getMessage()), titleWidth, 2);
        author = fit(font, Component.literal(video.author()), (int) ((width - 36) / META_SCALE));
        tooltip = font.width(semibold(getMessage())) > titleWidth * 2 || title.stream().anyMatch(t -> t.getString().endsWith("…"))
                ? getMessage() : null;
    }

    Component fullTitle() { return tooltip; }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX(), y = getY(), width = getWidth();
        boolean hovered = active && (isHovered() || isFocused());
        card(graphics, x, y, width, HEIGHT, hovered ? HOVER : SIDEBAR, hovered ? ACCENT : LINE);
        videoThumbnail(graphics, covers.texture(video, false), x + 5, y + 5, width - 10, POSTER_HEIGHT);
        var font = Minecraft.getInstance().font;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + width - 9, y + POSTER_HEIGHT + 1).scale(META_SCALE);
        durationBadge(graphics, font, video.duration(), 0, 0);
        pose.popMatrix();
        pose.pushMatrix();
        pose.translate(x + 10, y + 119).scale(TITLE_SCALE);
        for (int i = 0; i < title.size(); i++) graphics.text(font, title.get(i), 0, i * 20, TEXT, false);
        pose.popMatrix();
        pose.pushMatrix();
        pose.translate(x + 10, y + 154).scale(META_SCALE);
        graphics.text(font, author, 0, 0, MUTED, false);
        pose.popMatrix();
        if (hovered) Icon.PLAY.draw(graphics, x + width - 23, y + 147, 14, ACCENT);
    }
}
