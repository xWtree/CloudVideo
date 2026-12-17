package com.github.squi2rel.vp.provider.bilibili;

import com.github.squi2rel.vp.provider.IProviderSource;
import com.github.squi2rel.vp.provider.VideoInfo;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpClient;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BiliBiliVideoProviderTest {
    private static final String VISITOR = "{\"code\":0,\"data\":{\"b_3\":\"visitor-three\",\"b_4\":\"visitor-four\"}}";
    private static final String NAV = "{\"code\":-101,\"data\":{\"wbi_img\":{\"img_url\":\"https://i0.hdslb.com/bfs/wbi/7cd084941338484aae1ad9425b84077c.png\",\"sub_url\":\"https://i0.hdslb.com/bfs/wbi/4932caff0ff746eab6f01bf08b70ac45.png\"}}}";
    private static final String BV = "BV1pxMt6BEhi";
    private static final String META = "{\"bvid\":\"" + BV + "\",\"cid\":10,\"title\":\"标题含 } 与分号 ;\",\"duration\":90,\"pages\":[{\"cid\":10,\"duration\":35},{\"cid\":20,\"duration\":55}]}";
    private static final String PLAY = "{\"accept_quality\":[80,64],\"dash\":{\"video\":[{\"id\":80,\"baseUrl\":\"https://cdn.example/80.m4s\",\"bandwidth\":800},{\"id\":64,\"baseUrl\":\"https://cdn.example/64.m4s\",\"bandwidth\":600}],\"audio\":[{\"baseUrl\":\"https://cdn.example/audio.m4s\",\"bandwidth\":100}]}}";

    @Test
    void normalApiStillSelectsQualityAndCachesPerRequester() throws Exception {
        try (Scripted provider = new Scripted("{\"code\":0,\"data\":" + META + "}", "{\"code\":0,\"data\":" + PLAY + "}")) {
            VideoInfo first = provider.from(BV, source("first", 64)).get();
            VideoInfo second = provider.from(BV, source("second", 64)).get();
            assertEquals("https://cdn.example/64.m4s", first.path());
            assertEquals("second", second.playerName());
            assertEquals(35_000, first.durationMs());
            assertTrue(List.of(first.params()).contains("audio-file=https://cdn.example/audio.m4s"));
            assertEquals(2, provider.requests.size());
            verify(provider.client).shutdownNow();
        }
    }

    @Test
    void rejectedApiResolvesFromPublicPageWithoutCallingPlayApi() throws Exception {
        try (Scripted provider = new Scripted(new BiliBiliApiException(412), page(META, PLAY))) {
            VideoInfo info = provider.from("https://www.bilibili.com/video/" + BV, source("one", 80)).get();
            assertEquals("https://cdn.example/80.m4s", info.path());
            assertEquals("标题含 } 与分号 ;", info.name());
            assertEquals(BV, info.rawPath());
            assertEquals(2, provider.requests.size());
            assertEquals("https://www.bilibili.com/video/" + BV, provider.requests.get(1));
            assertEquals(info.path(), provider.from(BV, source("two", 80)).get().path());
            assertEquals(2, provider.requests.size());
        }
    }

    @Test
    void blockedApiAndPageBackOffAcrossVideosThenRecover() throws Exception {
        try (Scripted provider = new Scripted(new BiliBiliApiException(412), new BiliBiliApiException(412),
                "{\"code\":0,\"data\":" + META + "}", "{\"code\":0,\"data\":" + PLAY + "}")) {
            VideoInfo fallback = provider.from(BV + "?p=2", source("one", 80)).get();
            assertEquals("", fallback.path());
            assertEquals(BV + "?p=2", fallback.rawPath());
            assertEquals(-1L, fallback.expire());
            for (int i = 0; i < 10; i++) provider.from(BV + "?p=2", source("two", 80)).get();
            provider.from("BV1p98q6dErq", source("two", 80)).get();
            assertEquals(2, provider.requests.size());
            provider.time += 61_000;
            VideoInfo recovered = provider.from(BV + "?p=2", source("two", 80)).get();
            assertFalse(recovered.path().isBlank());
            assertEquals(55_000, recovered.durationMs());
            assertTrue(provider.requests.get(3).contains("cid=20"));
        }
    }

    @Test
    void neverUsesFirstPagePlaybackForSecondPage() throws Exception {
        try (Scripted provider = new Scripted(new BiliBiliApiException(412), page(META, PLAY))) {
            VideoInfo info = provider.from(BV + "?p=2", source("one", 80)).get();
            assertTrue(info.path().isBlank());
            assertEquals(BV + "?p=2", info.rawPath());
            assertEquals(55_000, info.durationMs());
            assertEquals(2, provider.requests.size());
        }
    }

    @Test
    void rejectsWrongVideoIdentityInPage() throws Exception {
        try (Scripted provider = new Scripted(new BiliBiliApiException(-352), page(META.replace(BV, "BV1p98q6dErq"), PLAY))) {
            VideoInfo info = provider.from(BV, source("one", 80)).get();
            assertTrue(info.path().isBlank());
            assertEquals(BV, info.rawPath());
        }
    }

    @Test
    void playApiRateLimitDoesNotTriggerAnotherProgressiveRequest() throws Exception {
        try (Scripted provider = new Scripted("{\"code\":0,\"data\":" + META + "}", "{\"code\":-352}")) {
            assertTrue(provider.from(BV, source("one", 80)).get().path().isBlank());
            provider.from("BV1p98q6dErq", source("two", 80)).get();
            assertEquals(2, provider.requests.size());
        }
    }

    @Test
    void ordinaryNetworkFailuresHaveShortNegativeCache() throws Exception {
        try (Scripted provider = new Scripted(new IOException("test failure"), new IOException("test failure"))) {
            assertTrue(provider.from(BV, source("one", 80)).get().path().isBlank());
            provider.from(BV, source("two", 80)).get();
            assertEquals(1, provider.requests.size());
            provider.time += 31_000;
            provider.from(BV, source("two", 80)).get();
            assertEquals(2, provider.requests.size());
        }
    }

    @Test
    void stoppedProviderCannotServeCachedValues() throws Exception {
        Scripted provider = new Scripted(new IOException("failure"));
        provider.from(BV, source("one", 80)).get();
        provider.close();
        assertTrue(provider.from(BV, source("one", 80)).isCancelled());
        assertEquals(1, provider.requests.size());
    }

    @Test
    void rejectedViewRecoversWithSignedApisAndVisitorCookie() throws Exception {
        try (Scripted provider = new Scripted(new BiliBiliApiException(412), VISITOR, NAV,
                "{\"code\":0,\"data\":" + META + "}", "{\"code\":0,\"data\":" + PLAY + "}")) {
            provider.signedRecovery = true;
            VideoInfo result = provider.from(BV, source("one", 80)).get();
            assertFalse(result.path().isBlank());
            assertEquals(5, provider.requests.size());
            assertTrue(provider.requests.get(3).contains("/x/web-interface/wbi/view?"));
            assertTrue(provider.requests.get(4).contains("/x/player/wbi/playurl?"));
            assertTrue(provider.requests.get(4).contains("w_rid="));
            var request = provider.request("https://api.bilibili.com/x/web-interface/nav");
            assertEquals("buvid3=visitor-three; buvid4=visitor-four", request.headers().firstValue("Cookie").orElseThrow());
        }
    }

    @Test
    void rejectedPlayUrlRecoversWithoutDiscardingAlreadyFetchedMetadata() throws Exception {
        try (Scripted provider = new Scripted("{\"code\":0,\"data\":" + META + "}",
                new BiliBiliApiException(412), VISITOR, NAV, "{\"code\":0,\"data\":" + PLAY + "}")) {
            provider.signedRecovery = true;
            VideoInfo result = provider.from(BV + "?p=2", source("one", 64)).get();
            assertEquals("https://cdn.example/64.m4s", result.path());
            assertEquals(55_000L, result.durationMs());
            assertEquals(5, provider.requests.size());
            assertTrue(provider.requests.get(4).contains("cid=20"));
        }
    }

    @Test
    void cacheIsIsolatedAcrossDifferentAuthenticatedSessions() throws Exception {
        try (Scripted provider = new Scripted("{\"code\":0,\"data\":" + META + "}", "{\"code\":0,\"data\":" + PLAY + "}",
                "{\"code\":0,\"data\":" + META + "}", "{\"code\":0,\"data\":" + PLAY + "}")) {
            provider.authentication = "SESSDATA=first-account";
            provider.from(BV, source("one", 80)).get();
            provider.authentication = "SESSDATA=second-account";
            provider.from(BV, source("two", 80)).get();
            assertEquals(4, provider.requests.size());
        }
    }

    @Test
    void authenticationHeadersCannotBeSentToMediaOrLookalikeHosts() {
        try (Scripted provider = new Scripted()) {
            provider.authentication = "SESSDATA=test-account";
            assertEquals("SESSDATA=test-account", provider.request("https://api.bilibili.com/x/web-interface/nav")
                    .headers().firstValue("Cookie").orElseThrow());
            assertThrows(IllegalArgumentException.class, () -> provider.request("https://api.bilibili.com.evil.example/view"));
            assertThrows(IllegalArgumentException.class, () -> provider.request("https://cdn.bilivideo.com/video.m4s"));
            assertThrows(IllegalArgumentException.class, () -> provider.request("http://api.bilibili.com/view"));
        }
    }

    private static String page(String metadata, String play) {
        return "<script>window.__INITIAL_STATE__ = {\"videoData\":" + metadata
                + "};(function(){})();</script><script>window.__playinfo__={\"code\":0,\"data\":" + play + "};</script>";
    }

    private static IProviderSource source(String name, int quality) {
        return new IProviderSource() {
            public String name() { return name; }
            public int bilibiliQualityLimit() { return quality; }
            public void reply(String text) { fail("Unexpected player reply: " + text); }
        };
    }

    private static final class Scripted extends BiliBiliVideoProvider {
        private final ArrayDeque<Object> replies = new ArrayDeque<>();
        private final List<String> requests = new ArrayList<>();
        private final HttpClient client = mock(HttpClient.class);
        private long time = 1_000_000L;
        private boolean signedRecovery;
        private String authentication = "";

        private Scripted(Object... responses) { replies.addAll(List.of(responses)); }
        protected long now() { return time; }
        protected HttpClient openClient() { return client; }
        protected String authenticationCookie() { return authentication; }
        protected void prepareApiSession(HttpClient client) throws Exception {
            if (!signedRecovery) throw new IllegalStateException("Session recovery unavailable in legacy fixtures");
            super.prepareApiSession(client);
        }
        protected CompletableFuture<VideoInfo> executeResolution(Supplier<VideoInfo> resolver) {
            try { return CompletableFuture.completedFuture(resolver.get()); }
            catch (Exception error) { return CompletableFuture.failedFuture(error); }
        }
        protected String fetch(HttpClient ignored, String url) throws Exception {
            requests.add(url);
            Object reply = replies.removeFirst();
            if (reply instanceof Exception error) throw error;
            return (String) reply;
        }
    }
}
