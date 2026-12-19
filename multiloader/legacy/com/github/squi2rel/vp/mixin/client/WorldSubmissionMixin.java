package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;

@Mixin(LevelRenderer.class)
abstract class WorldSubmissionMixin {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void cloudvideo$submit(PoseStack stack, LevelRenderState state, SubmitNodeCollector collector, CallbackInfo ci) {
        VideoPlayerClient.update();
        var ctx = new ClientHooks.WorldRenderContext(stack, Minecraft.getInstance().renderBuffers().bufferSource());
        ScreenRenderer.render(ctx);
        com.github.squi2rel.vp.creation.SelectionPreviewRenderer.renderWorld(ctx);
    }
}
