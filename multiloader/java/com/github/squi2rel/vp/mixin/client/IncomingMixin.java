package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.github.squi2rel.vp.network.VideoPayload;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class IncomingMixin {
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V", at = @At("HEAD"), cancellable = true)
    private void cloudvideo$onPacket(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!(packet.payload() instanceof VideoPayload payload)) return;
        ci.cancel();
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.getConnection() == (Object)this && ClientHooks.incoming != null) {
                ClientHooks.incoming.accept(payload, this);
            }
        });
    }
}
