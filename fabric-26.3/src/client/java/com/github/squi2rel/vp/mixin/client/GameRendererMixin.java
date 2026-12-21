package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.CameraRenderer;
import com.github.squi2rel.vp.ScreenRenderer;
import com.github.squi2rel.vp.VideoPlayerClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    // 光影已完成世界调色，此处沿用世界深度绘制 CloudVideo 屏幕。
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"))
    private void cloudvideo$drawScreens(CallbackInfo ci) {
        ScreenRenderer.drawScreensAfterWorld((GameRenderer) (Object) this);
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void videoplayer$postUpdate(CallbackInfo ci) {
        if (!CameraRenderer.isRendering()) VideoPlayerClient.postUpdate();
    }
}
