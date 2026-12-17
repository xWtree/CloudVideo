package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.ScreenRenderer;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CloudRenderer.class)
public class WorldRendererMixin {
    // 26.3 将云渲染移到 CloudRenderer，同时覆盖普通与 OIT 透明路径。
    @Inject(method = {"render(Lnet/minecraft/client/CloudStatus;Lcom/mojang/renderpearl/api/commands/RenderPass;)V", "renderOit"}, at = @At("HEAD"), cancellable = true)
    public void noClouds(CallbackInfo ci) {
        if (ScreenRenderer.skybox) ci.cancel();
    }
}
