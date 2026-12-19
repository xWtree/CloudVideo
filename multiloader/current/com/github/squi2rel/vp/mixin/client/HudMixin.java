package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.DeltaTracker;
import com.github.squi2rel.vp.creation.SelectionPreviewRenderer;

@Mixin(net.minecraft.client.gui.Hud.class)
abstract class HudMixin {
    @Inject(method = "extractCrosshair", at = @At("TAIL"))
    private void cloudvideo$preview(net.minecraft.client.gui.GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        SelectionPreviewRenderer.renderHud(graphics, delta);
    }
}
