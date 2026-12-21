package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.DataHolder;
import com.github.squi2rel.vp.i18n.VpTranslation;
import com.github.squi2rel.vp.network.ServerPacketHandler;
import com.github.squi2rel.vp.network.VideoPackets;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import static com.github.squi2rel.vp.DataHolder.server;

public class ScreenBroadcaster {
    private final VideoScreen screen;

    public ScreenBroadcaster(VideoScreen screen) {
        this.screen = screen;
    }

    public void send(byte[] data) {
        if (server == null) return;
        PlayerList pm = server.getPlayerList();
        for (var uuid : screen.area.playerSnapshot()) {
            ServerPlayer player = pm.getPlayer(uuid);
            if (player != null) {
                ServerPacketHandler.sendTo(player, data);
            }
        }
    }

    public void sendTo(java.util.UUID uuid, byte[] data) {
        if (uuid == null || data == null) return;
        if (server == null) return;
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player != null) {
            ServerPacketHandler.sendTo(player, data);
        }
    }

    public void syncPlaylist() {
        byte[] withRevision = null;
        byte[] legacy = null;
        for (var uuid : screen.area.playerSnapshot()) {
            if (com.github.squi2rel.vp.network.VideoProtocol.requestsQueueRevisions(DataHolder.handshakeToken(uuid))) {
                if (withRevision == null) withRevision = VideoPackets.updatePlaylist(List.of(screen), true);
                sendTo(uuid, withRevision);
            } else {
                if (legacy == null) legacy = VideoPackets.updatePlaylist(List.of(screen));
                sendTo(uuid, legacy);
            }
        }
    }

    public void syncIdlePlay() {
        if (server == null) return;
        PlayerList pm = server.getPlayerList();
        byte[] current = null;
        byte[] legacy = null;
        for (var uuid : screen.area.playerSnapshot()) {
            ServerPlayer player = pm.getPlayer(uuid);
            if (player == null) continue;
            boolean mutations = DataHolder.supportsIdlePlayMutations(uuid);
            byte[] data;
            if (mutations) {
                if (current == null) current = VideoPackets.idlePlay(screen, true);
                data = current;
            } else {
                if (legacy == null) legacy = VideoPackets.idlePlay(screen, false);
                data = legacy;
            }
            ServerPacketHandler.sendTo(player, data);
        }
    }

    public void playbackNotice(VpTranslation message, boolean error) {
        for (var uuid : screen.area.playerSnapshot()) {
            DataHolder.message(uuid, screen.serverPluginEpoch(), message);
        }
    }
}
