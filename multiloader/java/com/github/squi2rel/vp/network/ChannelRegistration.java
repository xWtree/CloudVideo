package com.github.squi2rel.vp.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import java.nio.charset.StandardCharsets;

/** Bukkit 仅向已声明监听的客户端发送插件消息，必须先注册再发握手。 */
public record ChannelRegistration() implements CustomPacketPayload {
    private static final Type<ChannelRegistration> ID =
            new Type<>(Identifier.fromNamespaceAndPath("minecraft", "register"));

    @Override public Type<ChannelRegistration> type() { return ID; }

    public void write(net.minecraft.network.FriendlyByteBuf buffer) {
        buffer.writeIdentifier(ID.id());
        buffer.writeBytes(VideoPayload.VIDEO_PAYLOAD_ID.toString().getBytes(StandardCharsets.UTF_8));
    }
}
