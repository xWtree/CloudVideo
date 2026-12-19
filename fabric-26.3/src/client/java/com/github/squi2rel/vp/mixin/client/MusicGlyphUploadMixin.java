package com.github.squi2rel.vp.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.mojang.blaze3d.font.TrueTypeGlyphProvider$Glyph$1")
abstract class MusicGlyphUploadMixin {
    @Redirect(method = "upload", at = @At(value = "INVOKE", target =
            "Lcom/mojang/renderpearl/api/commands/CommandEncoder;writeToTexture(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lcom/mojang/blaze3d/platform/NativeImage;IIII)V"))
    private void cloudvideo$uploadCoverage(CommandEncoder encoder, GpuTexture texture, NativeImage mask,
                                           int mip, int layer, int x, int y) {
        if (texture.getFormat() != GpuFormat.RGBA8_UNORM
                || !texture.getLabel().startsWith("cloudvideo:music_iris_")) {
            encoder.writeToTexture(texture, mask, mip, layer, x, y);
            return;
        }
        // 光影的普通文字管线读取 Alpha。仅在新字形入图集时转换覆盖率。
        try (var rgba = new NativeImage(mask.getWidth(), mask.getHeight(), false)) {
            for (int row = 0; row < mask.getHeight(); row++) {
                for (int column = 0; column < mask.getWidth(); column++) {
                    int alpha = Byte.toUnsignedInt(mask.getLuminanceOrAlpha(column, row));
                    rgba.setPixel(column, row, (alpha << 24) | 0xFFFFFF);
                }
            }
            encoder.writeToTexture(texture, rgba, mip, layer, x, y);
        }
    }
}