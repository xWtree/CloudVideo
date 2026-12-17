package com.github.squi2rel.vp.provider.paper;

import com.github.squi2rel.vp.FoliaScheduler;
import com.github.squi2rel.vp.HttpProxyConfig;
import com.github.squi2rel.vp.provider.IVideoProvider;
import com.github.squi2rel.vp.provider.VideoProviders;
import com.github.squi2rel.vp.provider.bilibili.BiliBiliVideoProvider;
import com.github.squi2rel.vp.provider.paper.douyin.DouyinProvider;

import java.util.List;

public final class PaperVideoProviders {
    private static List<IVideoProvider> registered = List.of();

    private PaperVideoProviders() {
    }

    public static synchronized void initialize(String proxy) {
        initialize(proxy, "");
    }

    public static synchronized void initialize(String proxy, String bilibiliCookie) {
        shutdown();
        HttpProxyConfig proxyConfig = HttpProxyConfig.parse(proxy);
        ProviderAsyncExecutor executor = runnable -> {
            FoliaScheduler.TaskHandle task = FoliaScheduler.runAsync(runnable);
            return task::cancel;
        };
        PaperBiliBiliVideoProvider bilibili = new PaperBiliBiliVideoProvider(executor, proxyConfig, bilibiliCookie);
        B23VideoProvider b23 = new B23VideoProvider(executor, proxyConfig, bilibili);
        DouyinProvider douyin = new DouyinProvider(executor, proxyConfig);
        // 替换默认公共线程池实现，直链和 b23 短链共用同一退避与生命周期。
        VideoProviders.providers.removeIf(provider -> provider instanceof BiliBiliVideoProvider);
        registered = List.of(b23, bilibili, douyin);
        VideoProviders.providers.addAll(0, registered);
    }

    public static synchronized void shutdown() {
        if (registered.isEmpty()) return;
        VideoProviders.providers.removeAll(registered);
        for (IVideoProvider provider : registered) {
            if (provider instanceof AutoCloseable closeable) {
                try {
                    closeable.close();
                } catch (Exception ignored) {
                }
            }
        }
        registered = List.of();
    }
}
