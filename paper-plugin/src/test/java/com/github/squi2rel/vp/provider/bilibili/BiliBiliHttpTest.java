package com.github.squi2rel.vp.provider.bilibili;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class BiliBiliHttpTest {
    @Test
    void responseBodyRejectsOversizedPayloadAndCancelsSubscription() {
        BiliBiliResponseBody body = new BiliBiliResponseBody();
        AtomicBoolean cancelled = new AtomicBoolean();
        body.onSubscribe(new Flow.Subscription() {
            public void request(long count) {}
            public void cancel() { cancelled.set(true); }
        });
        body.onNext(List.of(ByteBuffer.allocate(4 * 1024 * 1024 + 1)));
        assertTrue(body.getBody().toCompletableFuture().isCompletedExceptionally());
        assertTrue(cancelled.get());
    }

    @Test
    void httpRejectionIsTypedAndSlowBodiesHaveADeadline() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        CountDownLatch release = new CountDownLatch(1);
        server.createContext("/blocked", exchange -> {
            byte[] response = "rejected".getBytes();
            exchange.sendResponseHeaders(412, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.createContext("/slow", exchange -> {
            exchange.sendResponseHeaders(200, 10);
            exchange.getResponseBody().write('x');
            exchange.getResponseBody().flush();
            try { release.await(3, TimeUnit.SECONDS); }
            catch (InterruptedException error) { Thread.currentThread().interrupt(); }
            finally { exchange.close(); }
        });
        server.start();
        String origin = "http://127.0.0.1:" + server.getAddress().getPort();
        try (HttpClient client = HttpClient.newHttpClient(); Probe provider = new Probe()) {
            BiliBiliApiException error = assertThrows(BiliBiliApiException.class,
                    () -> provider.fetch(client, origin + "/blocked"));
            assertTrue(error.rateLimited());
            assertTimeoutPreemptively(Duration.ofSeconds(2), () ->
                    assertThrows(Exception.class, () -> provider.fetch(client, origin + "/slow")));
        } finally {
            release.countDown();
            server.stop(0);
        }
    }

    private static final class Probe extends BiliBiliVideoProvider {
        @Override
        protected HttpRequest request(String url) {
            return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMillis(200)).build();
        }
    }
}
