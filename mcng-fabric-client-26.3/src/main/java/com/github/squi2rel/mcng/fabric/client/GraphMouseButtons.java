package com.github.squi2rel.mcng.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;

/** 将 SDL 的按钮编号转换为既有图编辑器的左/右/中 0/1/2 约定。 */
public final class GraphMouseButtons {
    private GraphMouseButtons() {
    }

    public static int fromPlatform(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            default -> button;
        };
    }
}
