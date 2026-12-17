package com.github.squi2rel.vp.provider.paper;

import com.github.squi2rel.vp.HttpProxyConfig;
import com.github.squi2rel.vp.provider.VideoInfo;
import com.github.squi2rel.vp.provider.bilibili.BiliBiliVideoProvider;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** 将共享 B站解析接入插件已有的限流、调度和停用生命周期。 */
final class PaperBiliBiliVideoProvider extends BiliBiliVideoProvider {
    private final ResolutionTasks tasks;
    private final HttpProxyConfig proxy;
    private volatile String cookie;

    PaperBiliBiliVideoProvider(ProviderAsyncExecutor executor, HttpProxyConfig proxy) {
        this(executor, proxy, "");
    }

    PaperBiliBiliVideoProvider(ProviderAsyncExecutor executor, HttpProxyConfig proxy, String cookie) {
        this.tasks = new ResolutionTasks(executor);
        this.proxy = proxy;
        this.cookie = PaperBiliBiliConfig.validateCookie(cookie);
    }

    @Override
    protected CompletableFuture<VideoInfo> executeResolution(Supplier<VideoInfo> resolver) {
        return tasks.resolve(resolver);
    }

    @Override
    protected HttpClient openClient() {
        return proxy.configure(HttpClient.newBuilder()).connectTimeout(Duration.ofSeconds(15)).build();
    }

    @Override
    protected String authenticationCookie() {
        return cookie;
    }

    @Override
    public void close() {
        // 先令解析状态失效并中断 HTTP，再取消对外 Future，避免停用后回写。
        super.close();
        tasks.close();
        cookie = "";
    }

    private static final class ResolutionTasks extends AsyncVideoProvider {
        private ResolutionTasks(ProviderAsyncExecutor executor) {
            super(executor, 8);
        }

        private CompletableFuture<VideoInfo> resolve(Supplier<VideoInfo> resolver) {
            return submit(resolver::get);
        }
    }
}
