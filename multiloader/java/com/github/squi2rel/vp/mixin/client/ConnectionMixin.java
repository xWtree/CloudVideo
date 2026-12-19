package com.github.squi2rel.vp.mixin.client;

import com.github.squi2rel.vp.*;
import com.github.squi2rel.vp.platform.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.multiplayer.ClientPacketListener;

@Mixin(ClientPacketListener.class)
abstract class ConnectionMixin {
    @Inject(method = "handleLogin", at = @At("RETURN"))
    private void cloudvideo$join(CallbackInfo ci) {
        ((ClientPacketListener)(Object)this).send(
                new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
                        new com.github.squi2rel.vp.network.ChannelRegistration()));
        ClientHooks.join.forEach(callback -> callback.accept(this, null, Minecraft.getInstance()));
    }
    @Inject(method = "clearLevel", at = @At("HEAD"))
    private void cloudvideo$leave(CallbackInfo ci) {
        ClientHooks.disconnect.forEach(callback -> callback.accept(this, Minecraft.getInstance()));
    }
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void cloudvideo$command(String command, CallbackInfo ci) {
        if (ClientHooks.dispatcher.getRoot().getChild(command.split(" ", 2)[0]) == null) return;
        ci.cancel();
        var source = new ClientHooks.FabricClientCommandSource();
        try {
            ClientHooks.dispatcher.execute(command, source);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
            source.sendFeedback(net.minecraft.network.chat.Component.literal(error.getMessage()));
        }
    }
}
