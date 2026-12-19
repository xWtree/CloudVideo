package com.github.squi2rel.vp.render;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.renderpearl.api.textures.GpuTexture;

// 字形的位置和尺寸保持原值，图集使用标准 RGBA 文字格式。
public record RgbaMusicGlyph(GlyphBitmap glyph) implements GlyphBitmap {
    @Override public boolean isColored() { return true; }
    @Override public int getPixelWidth() { return glyph.getPixelWidth(); }
    @Override public int getPixelHeight() { return glyph.getPixelHeight(); }
    @Override public float getOversample() { return glyph.getOversample(); }
    @Override public float getBearingLeft() { return glyph.getBearingLeft(); }
    @Override public float getBearingTop() { return glyph.getBearingTop(); }

    @Override
    public void upload(int x, int y, GpuTexture texture) {
        glyph.upload(x, y, texture);
    }
}