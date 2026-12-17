package com.github.squi2rel.vp;

import com.github.squi2rel.vp.network.ByteBufUtils;
import com.github.squi2rel.vp.network.VideoHandshakeState;
import com.github.squi2rel.vp.network.VideoPacketType;
import com.github.squi2rel.vp.network.VideoPackets;
import com.github.squi2rel.vp.network.VideoProtocol;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** 真实重置包序列化与握手状态机；不把测试反射或 mock 放入插件。 */
class ResetHandshakeVersionTest {
    private final UUID uuid = UUID.randomUUID();
    private final AtomicReference<byte[]> sent = new AtomicReference<>();
    private Player player;
    private Object previousPlugin;
    private Object previousRunning;
    private String previousVersion;
    private MockedStatic<DataHolder> holder;

    @BeforeEach
    void setUp() throws Exception {
        synchronized (DataHolder.LOCK) {
            previousPlugin = field("plugin").get(null);
            previousRunning = field("running").get(null);
            previousVersion = VideoPlayerMain.version;
            VideoPlayerPaperPlugin owner = mock(VideoPlayerPaperPlugin.class);
            when(owner.isEnabled()).thenReturn(true);
            field("plugin").set(null, owner);
            field("running").set(null, true);
            onlineIds().add(uuid);
            VideoPlayerMain.version = "2.0.8";
        }
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);
        holder = mockStatic(DataHolder.class, CALLS_REAL_METHODS);
        // 只截获最终发送；重置包生成、版本选择、nonce和状态转换使用实际生产代码。
        holder.when(() -> DataHolder.sendTo(eq(player), any(byte[].class))).thenAnswer(call -> {
            sent.set(call.getArgument(1));
            return null;
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (holder != null) holder.close();
        synchronized (DataHolder.LOCK) {
            DataHolder.playerLeave(uuid);
            field("plugin").set(null, previousPlugin);
            field("running").set(null, previousRunning);
            VideoPlayerMain.version = previousVersion;
        }
    }

    @Test
    void unsolicitedResetAdvertisesRunningServerVersionBeforeClientConfigArrives() {
        assertTrue(DataHolder.sendResetHandshake(player));
        Reset reset = readReset();
        assertEquals("2.0.8|vp5", reset.token());
        assertTrue(VideoProtocol.compatible("2.0.8", reset.token()));
        assertFalse(VideoProtocol.compatible("2.0.7", reset.token()));
        assertEquals(VideoHandshakeState.RESET_SENT, DataHolder.handshakeState(uuid));
        assertFalse(DataHolder.protocolActive(uuid));
        assertNotEquals(0L, reset.nonce());
    }

    @Test
    void resetPreservesAPreviouslyNegotiatedLegacyProtocol() {
        VideoPlayerMain.version = "2.0.2";
        DataHolder.recordHandshakeToken(uuid, "2.0.1|vp2");
        assertTrue(DataHolder.sendResetHandshake(player));
        assertEquals("2.0.1|vp2", readReset().token());
    }

    @Test
    void resetStillRequiresFreshNonceAndRejectsRepeatedAcknowledgements() {
        assertTrue(DataHolder.sendResetHandshake(player));
        Reset reset = readReset();
        assertFalse(DataHolder.acceptHandshakeAck(uuid, reset.nonce() ^ 1L));
        assertFalse(DataHolder.protocolActive(uuid));
        assertTrue(DataHolder.acceptHandshakeAck(uuid, reset.nonce()));
        assertTrue(DataHolder.protocolActive(uuid));
        assertEquals(0L, DataHolder.handshakeNonce(uuid));
        assertFalse(DataHolder.acceptHandshakeAck(uuid, reset.nonce()));
    }

    @Test
    void offlinePlayerDoesNotReceiveResetOrCreateNonce() {
        when(player.isOnline()).thenReturn(false);
        assertFalse(DataHolder.sendResetHandshake(player));
        assertNull(sent.get());
        assertEquals(0L, DataHolder.handshakeNonce(uuid));
    }

    private Reset readReset() {
        assertNotNull(sent.get());
        ByteBuf buf = Unpooled.wrappedBuffer(sent.get());
        try {
            assertEquals(VideoPacketType.RESET_CLIENT, VideoPackets.readType(buf));
            String token = ByteBufUtils.readString(buf, 16);
            ByteBufUtils.readString(buf, 256);
            buf.readFloat();
            buf.readFloat();
            buf.readFloat();
            long nonce = buf.readLong();
            assertFalse(buf.isReadable());
            return new Reset(token, nonce);
        } finally {
            buf.release();
        }
    }

    private static Field field(String name) throws Exception {
        Field field = DataHolder.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    @SuppressWarnings("unchecked")
    private static Set<UUID> onlineIds() throws Exception {
        return (Set<UUID>) field("onlinePlayerIds").get(null);
    }

    private record Reset(String token, long nonce) {
    }
}
