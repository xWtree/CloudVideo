package com.github.squi2rel.vp.provider.bilibili;

import com.github.squi2rel.vp.provider.NamedProviderSource;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BiliBiliSignedNetworkSmokeTest {
    @Test
    void obtainsRealMediaUsingSignedRecoveryAfterSimulatedLegacyRejection() throws Exception {
        String bv = System.getenv("VIDEOPLAYER_BILIBILI_BV");
        Assumptions.assumeTrue(bv != null && !bv.isBlank());
        try (BiliBiliVideoProvider provider = new BiliBiliVideoProvider() {
            @Override
            protected String fetch(HttpClient client, String url) throws Exception {
                if (url.startsWith("https://api.bilibili.com/x/web-interface/view?")) {
                    throw new BiliBiliApiException(412, "simulated legacy view");
                }
                if (url.startsWith("https://www.bilibili.com/video/")) {
                    throw new AssertionError("Signed API recovery must produce media without HTML fallback");
                }
                return super.fetch(client, url);
            }
        }) {
            var info = provider.from(bv, new NamedProviderSource("signed-network-smoke")).get(90, TimeUnit.SECONDS);
            assertNotNull(info);
            assertFalse(info.path().isBlank(), "Signed recovery returned client fallback");
            assertTrue(info.durationMs() > 0);
        }
    }
}
