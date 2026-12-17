package com.github.squi2rel.vp.provider.paper;

import com.github.squi2rel.vp.HttpProxyConfig;
import com.github.squi2rel.vp.provider.NamedProviderSource;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BiliBiliNetworkSmokeTest {
    @Test
    void resolvesConfiguredVideoToAPlayableStream() throws Exception {
        String bv = System.getenv("VIDEOPLAYER_BILIBILI_BV");
        Assumptions.assumeTrue(bv != null && !bv.isBlank());
        try (PaperBiliBiliVideoProvider provider = new PaperBiliBiliVideoProvider(task -> {
            task.run();
            return () -> {};
        }, HttpProxyConfig.parse(System.getenv("VIDEOPLAYER_NETWORK_PROXY")))) {
            var info = provider.from(bv, new NamedProviderSource("network-smoke")).get(90, TimeUnit.SECONDS);
            assertNotNull(info);
            assertFalse(info.path().isBlank(), "Expected a media stream, received client fallback");
            assertTrue(info.durationMs() > 0);
        }
    }
}
