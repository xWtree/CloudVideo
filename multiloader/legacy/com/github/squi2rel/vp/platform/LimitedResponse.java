package com.github.squi2rel.vp.platform;

import java.io.IOException;
import java.net.http.HttpResponse.BodySubscriber;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

// Java 21 缺少 BodySubscribers.limiting，在交给下游解析之前限制响应大小。
public final class LimitedResponse {
    private LimitedResponse() {}

    public static <T> BodySubscriber<T> wrap(BodySubscriber<T> downstream, long limit) {
        return new BodySubscriber<>() {
            private Flow.Subscription subscription;
            private long remaining = limit;
            private boolean done;

            public CompletionStage<T> getBody() { return downstream.getBody(); }

            public void onSubscribe(Flow.Subscription incoming) {
                subscription = incoming;
                downstream.onSubscribe(incoming);
            }

            public void onNext(List<ByteBuffer> buffers) {
                if (done) return;
                for (var buffer : buffers) {
                    remaining -= buffer.remaining();
                    if (remaining < 0) {
                        subscription.cancel();
                        onError(new IOException("Response exceeds " + limit + " bytes"));
                        return;
                    }
                }
                downstream.onNext(buffers);
            }

            public void onError(Throwable error) {
                if (done) return;
                done = true;
                downstream.onError(error);
            }

            public void onComplete() {
                if (done) return;
                done = true;
                downstream.onComplete();
            }
        };
    }
}
