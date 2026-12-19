package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;

@Mixin(LevelExtractor.class)
abstract class WorldExtractionMixin {
    @Inject(method = "extract", at = @At("TAIL"))
    private void cloudvideo$extract(DeltaTracker delta, Camera camera, float partial, CallbackInfo ci) {
        ScreenRenderer.extract(new ClientHooks.LevelExtractionContext(camera));
    }
}
