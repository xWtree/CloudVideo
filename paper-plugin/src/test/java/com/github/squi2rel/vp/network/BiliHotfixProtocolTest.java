package com.github.squi2rel.vp.network;

import com.github.squi2rel.vp.ServerConfig;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BiliHotfixProtocolTest {
    @Test
    void hotfixKeepsTheExistingClientWireTokenWithoutAcceptingUnknownReleases() {
        assertEquals("2.0.8|vp5", VideoProtocol.token("2.0.9"));
        assertEquals("2.0.8|vp5", VideoProtocol.handshakeToken("2.0.9"));
        assertTrue(VideoProtocol.compatible("2.0.9", "2.0.8|vp5"));
        assertTrue(VideoProtocol.compatible("2.0.8", VideoProtocol.token("2.0.9")));
        assertEquals("2.0.8|vp5", VideoProtocol.responseToken("2.0.9", "2.0.8|vp5"));
        assertFalse(VideoProtocol.compatible("2.0.9", "2.0.8|vp6"));
        assertFalse(VideoProtocol.compatible("2.0.9", "2.0.7|vp5"));
        assertTrue(VideoProtocol.compatible("2.0.9", "2.0.10|vp5"));
        assertFalse(VideoProtocol.compatible("2.0.10", "2.0.11|vp5"));
        assertEquals("2.0.8|vp5", VideoProtocol.token("2.0.10"));
        assertTrue(VideoProtocol.compatible("2.0.8", VideoProtocol.token("2.0.10")));
        assertEquals("2.0.9", VideoProtocol.displayVersion("2.0.9|vp5"));
    }

    @Test
    void unsolicitedResetAndSubsequentConfigRemainReadableBy208Client() {
        var reset = Unpooled.wrappedBuffer(VideoPackets.resetClient(VideoProtocol.token("2.0.10"), new ServerConfig(), 123L));
        var config = Unpooled.wrappedBuffer(VideoPackets.config(VideoProtocol.responseToken("2.0.9", "2.0.8|vp5"), new ServerConfig()));
        try {
            reset.readByte();
            config.readByte();
            assertEquals("2.0.8|vp5", ByteBufUtils.readString(reset, 16));
            assertEquals("2.0.8|vp5", ByteBufUtils.readString(config, 16));
        } finally {
            reset.release();
            config.release();
        }
    }
}
