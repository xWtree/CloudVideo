package com.github.squi2rel.vp.mixin.client;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.github.squi2rel.vp.render.RgbaMusicGlyph;
import net.minecraft.client.gui.font.GlyphStitcher;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GlyphStitcher.class)
abstract class MusicGlyphStitcherMixin {
    @Shadow @Final private Identifier texturePrefix;

    @ModifyVariable(method = "stitch", at = @At("HEAD"), argsOnly = true)
    private GlyphBitmap cloudvideo$useRgbaAtlas(GlyphBitmap bitmap) {
        if (bitmap.isColored()
                || !texturePrefix.getNamespace().equals("cloudvideo")
                || !texturePrefix.getPath().startsWith("music_iris_")) {
            return bitmap;
        }
        return new RgbaMusicGlyph(bitmap);
    }
}
