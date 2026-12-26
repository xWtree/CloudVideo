package com.github.squi2rel.vp.creation;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 只允许列表可见部分接收输入。坐标采用上一帧实际绘制的位置。 */
abstract class CloudVideoListItem extends CloudVideoButton {
    private final int contentY;
    private int clipTop;
    private int clipBottom;

    CloudVideoListItem(int x, int y, int width, int height, Component title, boolean selected, Runnable action) {
        super(x, y, width, height, title, false, selected, action);
        this.contentY = y;
    }

    void place(int scroll, int top, int bottom) {
        clipTop = top;
        clipBottom = bottom;
        int y = top + contentY - scroll;
        setY(y);
        visible = y < bottom && y + getHeight() > top;
    }

    @Override
    public boolean isMouseOver(double x, double y) {
        return visible && y >= clipTop && y < clipBottom && super.isMouseOver(x, y);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return isMouseOver(event.x(), event.y()) && super.mouseClicked(event, doubleClick);
    }
}
