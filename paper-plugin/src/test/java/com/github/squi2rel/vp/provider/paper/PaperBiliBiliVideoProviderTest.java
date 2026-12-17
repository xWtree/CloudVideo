package com.github.squi2rel.vp.provider.paper;

import com.github.squi2rel.vp.HttpProxyConfig;
import com.github.squi2rel.vp.provider.NamedProviderSource;
import com.github.squi2rel.vp.provider.VideoInfo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PaperBiliBiliVideoProviderTest {
    @Test
    void queuesOnlyEightNetworkResolutionsAndCancelsAllOnClose() {
        List<Runnable> scheduled = new ArrayList<>();
        AtomicInteger cancelled = new AtomicInteger();
        PaperBiliBiliVideoProvider provider = new PaperBiliBiliVideoProvider(task -> {
            scheduled.add(task);
            return cancelled::incrementAndGet;
        }, HttpProxyConfig.parse(""));
        List<CompletableFuture<VideoInfo>> pending = new ArrayList<>();
        NamedProviderSource source = new NamedProviderSource("tester");
        for (int i = 0; i < 8; i++) pending.add(provider.from("BV1pxMt6BEhi", source));
        assertEquals(8, scheduled.size());
        assertTrue(provider.from("BV1pxMt6BEhi", source).isCompletedExceptionally());
        provider.close();
        assertEquals(8, cancelled.get());
        assertTrue(pending.stream().allMatch(CompletableFuture::isCancelled));
        scheduled.forEach(Runnable::run);
        assertTrue(provider.from("BV1pxMt6BEhi", source).isCancelled());
        provider.close();
        assertEquals(8, cancelled.get());
    }

    @Test
    void usesConfiguredProxy() {
        try (PaperBiliBiliVideoProvider provider = new PaperBiliBiliVideoProvider(task -> () -> {},
                HttpProxyConfig.parse("http://127.0.0.1:8888"));
             var client = provider.openClient()) {
            assertTrue(client.proxy().isPresent());
        }
    }
}
