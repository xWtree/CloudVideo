package com.github.squi2rel.vp.platform;

import com.github.squi2rel.vp.network.VideoPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import java.util.ArrayList;
import java.util.List;
import java.util.function.*;

// 注册和派发全部限定在 Minecraft 客户端线程，连接切换不重复注册。
public final class ClientHooks {
    private ClientHooks() {}
    public interface Join { void accept(Object listener, Object sender, Minecraft client); }
    public interface Attack { boolean click(Minecraft client, Object player, int count); }
    public interface Use { InteractionResult click(Object player, Object level, InteractionHand hand, BlockHitResult hit); }
    public record WorldRenderContext(com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.MultiBufferSource consumers) {}
    public record LevelExtractionContext(Camera camera) {}
    public record LevelRenderContext(SubmitNodeCollector submitNodeCollector) {}
    public static final List<Consumer<Minecraft>> ticks = new ArrayList<>();
    public static final List<Consumer<Minecraft>> stop = new ArrayList<>();
    public static final List<Join> join = new ArrayList<>();
    public static final List<BiConsumer<Object,Minecraft>> disconnect = new ArrayList<>();
    public static final List<Attack> attack = new ArrayList<>();
    public static final List<Use> use = new ArrayList<>();
    public static final CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
    public static BiConsumer<VideoPayload,Object> incoming;
    public static boolean present(String name) {
        try { Class.forName(name, false, ClientHooks.class.getClassLoader()); return true; }
        catch (ClassNotFoundException | LinkageError absent) { return false; }
    }
    public static void receiver(Object id, BiConsumer<VideoPayload,Object> handler) { incoming = handler; }
    public static boolean canSend(Object id) { return Minecraft.getInstance().getConnection() != null; }
    public static void send(VideoPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.send(new ServerboundCustomPayloadPacket(payload));
    }
    public static KeyMapping key(KeyMapping key) {
        var options = Minecraft.getInstance().options;
        KeyMapping[] next = java.util.Arrays.copyOf(options.keyMappings, options.keyMappings.length + 1);
        next[next.length - 1] = key;
        ((com.github.squi2rel.vp.mixin.client.KeyAccess)(Object)options).cloudvideo$setKeys(next);
        KeyMapping.resetMapping();
        return key;
    }
    public static void commands(BiConsumer<CommandDispatcher<FabricClientCommandSource>,Object> callback) {
        callback.accept(dispatcher,null);
    }
    public static final class FabricClientCommandSource {
        public void sendFeedback(Component message) {
            var player = Minecraft.getInstance().player;
            if (player != null) player.sendSystemMessage(message);
        }
    }
    public static final class ClientCommands {
        public static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
            return LiteralArgumentBuilder.literal(name);
        }
        public static <T> RequiredArgumentBuilder<FabricClientCommandSource,T> argument(String name, ArgumentType<T> type) {
            return RequiredArgumentBuilder.argument(name,type);
        }
    }
}
