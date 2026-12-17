package com.github.squi2rel.vp.provider.bilibili;

import java.io.ByteArrayOutputStream;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

/** 在请求超时覆盖完整正文的同时限制内存；不使用无读取期限的 InputStream。 */
final class BiliBiliResponseBody implements HttpResponse.BodySubscriber<String> {
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final CompletableFuture<String> result = new CompletableFuture<>();
    private Flow.Subscription subscription;

    @Override
    public CompletionStage<String> getBody() {
        return result;
    }

    @Override
    public void onSubscribe(Flow.Subscription value) {
        subscription = value;
        value.request(1);
    }

    @Override
    public void onNext(List<ByteBuffer> buffers) {
        for (ByteBuffer buffer : buffers) {
            if (buffer.remaining() > MAX_BYTES - output.size()) {
                subscription.cancel();
                result.completeExceptionally(new IllegalStateException("Bilibili response exceeds size limit"));
                return;
            }
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            output.writeBytes(bytes);
        }
        subscription.request(1);
    }

    @Override
    public void onError(Throwable error) {
        result.completeExceptionally(error);
    }

    @Override
    public void onComplete() {
        result.complete(output.toString(StandardCharsets.UTF_8));
    }
}
