package com.github.squi2rel.vp.creation;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.scrollbar;

/** 统一管理列表的线性滚动、裁切、滚动条和点击坐标。 */
final class CloudVideoCatalogView {
    private final CloudVideoScroll scroll = new CloudVideoScroll();
    private final ArrayList<CloudVideoListItem> items = new ArrayList<>();
    private int x, width, top, bottom, stride, content;
    private double wheelStep;
    private double pending;
    private int drawnOffset = -1;
    private boolean dragging;
    private double grabOffset;

    void clear() {
        items.clear();
        drawnOffset = -1;
        dragging = false;
    }

    void configure(int x, int width, int top, int bottom, int rows, int stride, int gap, double wheelStep) {
        this.x = x;
        this.width = width;
        this.top = top;
        this.bottom = bottom;
        this.stride = stride;
        this.wheelStep = wheelStep;
        content = Math.max(0, rows * stride - gap);
        scroll.bounds(content, bottom - top);
    }

    void add(CloudVideoListItem item) {
        items.add(item);
        item.place((int) Math.round(scroll.position()), top, bottom);
    }

    void reset() {
        scroll.jump(0);
        pending = 0;
        dragging = false;
    }

    void stop() {
        scroll.stop();
        pending = 0;
        dragging = false;
    }

    void jump(double pixels) {
        pending = 0;
        scroll.jump(pixels);
        place();
    }

    double position() { return scroll.position(); }
    int centerRow() { return (int) ((scroll.position() + (bottom - top) * .5) / stride); }
    int firstRow() { return (int) scroll.position() / stride; }
    int lastRow() { return (int) (scroll.position() + bottom - top - 1) / stride; }
    boolean atEnd() { return scroll.limit() > 0 && scroll.position() >= scroll.limit() - .01; }

    boolean contains(double mouseX, double mouseY) {
        return !items.isEmpty() && mouseX >= x && mouseX < x + width && mouseY >= top && mouseY < bottom;
    }

    boolean wheel(double amount, boolean canExtend) {
        if (!Double.isFinite(amount) || amount == 0 || items.isEmpty()) return false;
        double pixels = Math.clamp(-amount * wheelStep, top - bottom, bottom - top);
        if (pixels * pending < 0) pending = 0;
        double origin = (scroll.target() - scroll.position()) * pixels < 0 ? scroll.position() : scroll.target();
        double desired = origin + pixels;
        double remainder = desired - Math.clamp(desired, 0, scroll.limit());
        if (canExtend) pending = Math.clamp(pending + remainder, top - bottom, bottom - top);
        else pending = 0;
        return scroll.move(pixels, wheelStep, System.nanoTime()) || pending != 0;
    }

    boolean nearEdge(int direction) {
        return direction > 0 ? scroll.limit() - scroll.target() <= wheelStep * 1.5 : scroll.target() <= wheelStep * 1.5;
    }

    void extend(int rows, int gap, int shift) {
        content = rows * stride - gap;
        scroll.rebase(content, bottom - top, shift * stride);
        if (pending != 0) scroll.move(pending, wheelStep, System.nanoTime());
        pending = 0;
        drawnOffset = -1;
    }

    void clearPending() { pending = 0; }

    void advance() {
        if (items.isEmpty()) return;
        scroll.advance(System.nanoTime());
        place();
    }

    private void place() {
        int offset = (int) Math.round(scroll.position());
        if (drawnOffset == offset) return;
        drawnOffset = offset;
        for (var item : items) item.place(offset, top, bottom);
    }

    Component draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (items.isEmpty()) return null;
        Component tooltip = null;
        boolean inside = contains(mouseX, mouseY);
        graphics.enableScissor(x, top, x + width - 6, bottom);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(0, (float) (drawnOffset - scroll.position()));
        try {
            for (var item : items) {
                if (!item.visible) continue;
                item.extractRenderState(graphics, inside ? mouseX : -1, inside ? mouseY : -1, delta);
                if (inside && item instanceof CloudVideoGridTile tile && item.isMouseOver(mouseX, mouseY))
                    tooltip = tile.fullTitle();
            }
        } finally {
            pose.popMatrix();
            graphics.disableScissor();
        }
        scrollbar(graphics, x + width - 4, top, bottom - top, content, bottom - top, drawnOffset);
        return tooltip;
    }

    boolean press(double mouseX, double mouseY) {
        if (scroll.limit() <= 0 || !contains(mouseX, mouseY) || mouseX < x + width - 8) return false;
        int travel = travel();
        double thumb = travel * scroll.position() / scroll.limit();
        int size = bottom - top - travel;
        double relative = mouseY - top - thumb;
        grabOffset = relative >= 0 && relative <= size ? relative : size * .5;
        dragging = true;
        drag(mouseY);
        return true;
    }

    private int travel() {
        int height = bottom - top;
        return Math.max(1, height - Math.max(22, height * height / Math.max(1, content)));
    }

    boolean drag(double mouseY) {
        if (!dragging) return false;
        jump((mouseY - top - grabOffset) * scroll.limit() / travel());
        return true;
    }

    boolean release() {
        boolean wasDragging = dragging;
        dragging = false;
        return wasDragging;
    }
}
