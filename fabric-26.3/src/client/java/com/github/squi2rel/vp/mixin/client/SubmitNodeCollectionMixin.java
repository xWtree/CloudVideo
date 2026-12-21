package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.ScreenRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SubmitNodeCollection.class)
public class SubmitNodeCollectionMixin {
    @Inject(method = "submitNameTag", at = @At("HEAD"), cancellable = true)
    private void cloudvideo$occludeNameTag(PoseStack pose, Vec3 attachment, int yOffset, Component label,
                                            boolean seeThrough, int light, CameraRenderState camera, CallbackInfo callback) {
        if (attachment == null) return;
        // 与原版名称牌使用同一锚点，并复用屏幕实际绘制的三角形。
        var anchor = new Vector3f((float) attachment.x, (float) (attachment.y + .5), (float) attachment.z);
        pose.last().pose().transformPosition(anchor);
        if (ScreenRenderer.occludesNameTag(anchor)) callback.cancel();
    }
}
