package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.github.squi2rel.vp.network.VideoPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.network.codec.StreamCodec;

// 仅处理插件自己的通道，其他载荷交给游戏和加载器。
@Mixin(targets = "net.minecraft.network.protocol.common.custom.CustomPacketPayload$1")
abstract class PayloadCodecMixin {
    // 只编码本模组创建的注册报文，不覆盖其他加载器的 minecraft:register 编解码器。
    @Inject(method = "encode(Lnet/minecraft/network/FriendlyByteBuf;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
            at = @At("HEAD"), cancellable = true)
    private void cloudvideo$register(net.minecraft.network.FriendlyByteBuf buffer,
            net.minecraft.network.protocol.common.custom.CustomPacketPayload payload, CallbackInfo ci) {
        if (payload instanceof com.github.squi2rel.vp.network.ChannelRegistration registration) {
            registration.write(buffer);
            ci.cancel();
        }
    }

    @Inject(method = "findCodec", at = @At("HEAD"), cancellable = true)
    private void cloudvideo$codec(Identifier id, CallbackInfoReturnable<StreamCodec<?, ?>> cir) {
        if (VideoPayload.VIDEO_PAYLOAD_ID.equals(id)) cir.setReturnValue(VideoPayload.CODEC);
    }
}
