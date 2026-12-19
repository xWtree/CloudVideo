package com.github.squi2rel.vp.creation;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class CloudVideoPanelGrid {
    static final int CONTROL_HEIGHT = 32;
    static final int GAP = 8;
    static final int INSET = 20;
    static final int OPTIONS_WIDTH = 408;
    static final int CONTENT_X = 201;
    static final int RIGHT_INSET = 25;
    static final int SIDEBAR_WIDTH = 176;

    private CloudVideoPanelGrid() {}

    static int columnX(int x, int width, int count, int index) {
        return x + (width - (count - 1) * GAP) * index / count + index * GAP;
    }

    static int columnWidth(int width, int count, int index) {
        return columnX(0, width, count, index + 1) - columnX(0, width, count, index) - GAP;
    }

    static void title(GuiGraphicsExtractor graphics, Font font, Component title, int x, int y, int width) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y).scale(1.4f);
        CloudVideoSkin.label(graphics, font, CloudVideoSkin.semibold(title), 0, 0, (int) (width / 1.4f), CloudVideoSkin.TEXT);
        pose.popMatrix();
    }

    static void section(GuiGraphicsExtractor graphics, Font font, Component title, int x, int y, int width, int height) {
        CloudVideoSkin.card(graphics, x, y, width, height, CloudVideoSkin.SIDEBAR);
        CloudVideoSkin.label(graphics, font, CloudVideoSkin.semibold(title),
                x + INSET, y + 23, width - 2 * INSET, CloudVideoSkin.TEXT);
    }

    static void settingLabel(GuiGraphicsExtractor graphics, Font font, Component title, int x, int y, int width) {
        CloudVideoSkin.label(graphics, font, title, x, y + CONTROL_HEIGHT / 2, width, CloudVideoSkin.MUTED);
    }
}
