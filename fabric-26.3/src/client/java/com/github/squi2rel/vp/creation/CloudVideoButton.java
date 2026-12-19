package com.github.squi2rel.vp.creation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

class CloudVideoButton extends AbstractWidget {
    private final Runnable action;
    private final boolean prominent;
    protected boolean selected;
    private Component caption;
    private int leftInset;
    private Icon glyph;
    private Icon leadingGlyph;

    CloudVideoButton(int x, int y, int width, int height, Component label, boolean prominent, boolean selected, Runnable action) {
        super(x, y, width, height, label);
        this.action = action;
        this.prominent = prominent;
        this.selected = selected;
        setMessage(label);
    }

    @Override
    public void setMessage(Component label) {
        if (caption != null && label.equals(getMessage())) return;
        super.setMessage(label);
        updateCaption();
    }

    void setSelected(boolean selected) {
        if (this.selected == selected) return;
        this.selected = selected;
        updateCaption();
    }

    void leftAlign(int inset) {
        leftInset = inset;
        updateCaption();
    }

    CloudVideoButton iconOnly(Icon icon) {
        glyph = icon;
        return this;
    }

    void leadingIcon(Icon icon) {
        leadingGlyph = icon;
        leftAlign(34);
    }

    private void updateCaption() {
        int width = getWidth();
        var font = Minecraft.getInstance().font;
        int available = Math.max(1, width - (leftInset > 0 ? leftInset + 9 : width < 34 ? 4 : 13));
        Component label = getMessage();
        caption = fit(font, prominent || selected ? semibold(label) : label, available);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        boolean highlighted = active && (isHovered() || isFocused());
        int background = prominent && active ? ACCENT : controlBackground(active ? CARD : SIDEBAR, selected, highlighted);
        int color = prominent && active ? ON_ACCENT : active ? TEXT : DISABLED;
        if (selected || prominent || leftInset == 0 || highlighted) {
            rounded(graphics, getX(), getY(), getWidth(), getHeight(), background);
        }
        if (glyph != null) {
            int size = 14;
            glyph.draw(graphics, getX() + (getWidth() - size) / 2, getY() + (getHeight() - size) / 2,
                    size, color);
            return;
        }
        if (leadingGlyph != null) {
            leadingGlyph.draw(graphics, getX() + 9, getY() + (getHeight() - 18) / 2, 18,
                    !active ? DISABLED : prominent ? ON_ACCENT : selected ? ACCENT : MUTED);
        }
        var font = Minecraft.getInstance().font;
        int inset = leftInset > 0 ? leftInset : Math.max(3, (getWidth() - font.width(caption)) / 2);
        graphics.text(font, caption, getX() + inset, getY() + getHeight() / 2, color, false);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        action.run();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!active || !visible || !event.isSelection()) return false;
        action.run();
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
