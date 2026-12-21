package com.github.squi2rel.vp.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VideoPacketsClientConfigTest {
    @Test
    void advertisesQueueEditingWithoutChangingTheHandshakeVersion() {
        ByteBuf buf = Unpooled.wrappedBuffer(VideoPackets.clientConfig("2.0.57", true));
        try {
            assertEquals(VideoPacketType.CONFIG, VideoPackets.readType(buf));
            String token = ByteBufUtils.readString(buf, VideoProtocol.MAX_TOKEN_BYTES);
            assertEquals("2.0.21|vp05", token);
            assertTrue(VideoProtocol.requestsQueueRevisions(token));
            assertFalse(VideoProtocol.requestsQueueRevisions("2.0.21|vp5"));
            assertEquals(VideoProtocol.wireRevision("2.0.21|vp5"), VideoProtocol.wireRevision(token));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void carriesTheCurrentTokenForA204Client() {
        ByteBuf buf = Unpooled.wrappedBuffer(VideoPackets.clientConfig("2.0.4"));
        try {
            assertEquals(VideoPacketType.CONFIG, VideoPackets.readType(buf));
            assertEquals("2.0.4|vp5", ByteBufUtils.readString(buf, VideoProtocol.MAX_TOKEN_BYTES));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void carriesTheReleased202TokenForA203Client() {
        ByteBuf buf = Unpooled.wrappedBuffer(VideoPackets.clientConfig("2.0.3"));
        try {
            assertEquals(VideoPacketType.CONFIG, VideoPackets.readType(buf));
            assertEquals("2.0.2|vp5", ByteBufUtils.readString(buf, VideoProtocol.MAX_TOKEN_BYTES));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }
}
