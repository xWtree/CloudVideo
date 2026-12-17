package com.github.squi2rel.vp.provider.bilibili;

import org.junit.jupiter.api.Test;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.*;

class BiliBiliApiSessionTest {
    private static final String NAV = "{\"code\":-101,\"data\":{\"wbi_img\":{\"img_url\":\"https://i0.hdslb.com/bfs/wbi/7cd084941338484aae1ad9425b84077c.png\",\"sub_url\":\"https://i0.hdslb.com/bfs/wbi/4932caff0ff746eab6f01bf08b70ac45.png\"}}}";

    @Test
    void signsAFixedReferenceVectorAndDoesNotMutateParameters() throws Exception {
        String key = BiliWbiSignature.mixinKey("https://example.com/7cd084941338484aae1ad9425b84077c.png",
                "https://example.com/4932caff0ff746eab6f01bf08b70ac45.png");
        assertEquals("ea1db124af3c7062474693fa704f4ff8", key);
        var params = Map.of("foo", "114", "bar", "514", "baz", "1919810");
        URI signed = BiliWbiSignature.signedUri("https://api.bilibili.com/test", params, key, 1702204169L);
        assertEquals("bar=514&baz=1919810&foo=114&wts=1702204169&w_rid=6149fdadf571698ca7e6a567265cd0ee", signed.getRawQuery());
        assertEquals(3, params.size());
        assertFalse(BiliWbiSignature.signedUri("https://api.bilibili.com/test", Map.of("value", " !'()*中"), key, 1L).getRawQuery().contains("%21"));
    }

    @Test
    void acceptsAnonymousNavAndCachesSessionWithoutOverwritingConfiguredBuvid() throws Exception {
        try (BiliBiliApiSession session = new BiliBiliApiSession()) {
            AtomicInteger calls = new AtomicInteger();
            BiliBiliApiSession.Fetcher fetcher = url -> {
                calls.incrementAndGet();
                return url.endsWith("/spi") ? "{\"code\":0,\"data\":{\"b_3\":\"visitor-three\",\"b_4\":\"visitor-four\"}}" : NAV;
            };
            session.prepare(fetcher, 1_000L);
            session.prepare(fetcher, 2_000L);
            assertEquals(2, calls.get());
            assertEquals("SESSDATA=test; buvid3=own; buvid4=visitor-four", session.cookie("SESSDATA=test; buvid3=own"));
            String signed = session.signedUrl("https://api.bilibili.com/x/web-interface/view?bvid=BV1fc411B7Ak", 2_000L);
            assertTrue(signed.startsWith("https://api.bilibili.com/x/web-interface/wbi/view?"));
            assertTrue(signed.contains("w_rid="));
            assertTrue(session.signedUrl("https://api.bilibili.com/x/player/playurl?bvid=BV1fc411B7Ak&cid=10&qn=80", 2_000L).contains("/x/player/wbi/playurl?"));
            session.close();
            assertEquals("", session.cookie(""));
            assertThrows(CancellationException.class, () -> session.prepare(fetcher, 3_000L));
        }
    }

    @Test
    void failedSessionInitializationIsBoundedAndCanRetryAfterCooldown() {
        try (BiliBiliApiSession session = new BiliBiliApiSession()) {
            AtomicInteger calls = new AtomicInteger();
            BiliBiliApiSession.Fetcher blocked = url -> { calls.incrementAndGet(); throw new BiliBiliApiException(412); };
            assertThrows(BiliBiliApiException.class, () -> session.prepare(blocked, 1_000L));
            assertThrows(IllegalStateException.class, () -> session.prepare(blocked, 2_000L));
            assertEquals(2, calls.get());
            assertThrows(BiliBiliApiException.class, () -> session.prepare(blocked, 62_000L));
            assertEquals(4, calls.get());
        }
    }

    @Test
    void closeDoesNotWaitForNetworkInitializationAndPreventsLatePublication() throws Exception {
        BiliBiliApiSession session = new BiliBiliApiSession();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (var executor = Executors.newSingleThreadExecutor()) {
            var task = executor.submit(() -> {
                try {
                    session.prepare(url -> { entered.countDown(); release.await(2, TimeUnit.SECONDS); return NAV; }, 1_000L);
                    return false;
                } catch (CancellationException expected) { return true; }
                catch (Exception unexpected) { throw new RuntimeException(unexpected); }
            });
            assertTrue(entered.await(1, TimeUnit.SECONDS));
            assertTimeoutPreemptively(java.time.Duration.ofMillis(500), session::close);
            release.countDown();
            assertTrue(task.get(2, TimeUnit.SECONDS));
            assertEquals("", session.cookie(""));
        } finally { release.countDown(); session.close(); }
    }
}
