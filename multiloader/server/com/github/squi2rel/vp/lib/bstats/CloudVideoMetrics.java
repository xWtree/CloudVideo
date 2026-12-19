package com.github.squi2rel.vp.lib.bstats;

import com.github.squi2rel.vp.FoliaScheduler;
import com.github.squi2rel.vp.VideoPlayerMain;
import org.bstats.MetricsBase;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;

public final class CloudVideoMetrics implements AutoCloseable {
    private static final int SERVICE_ID = 36127;
    private MetricsBase metrics;
    private FoliaScheduler.TaskHandle initialization = FoliaScheduler.TaskHandle.NONE;
    private FoliaScheduler.TaskHandle sample = FoliaScheduler.TaskHandle.NONE;
    private boolean closed;

    private CloudVideoMetrics() {
    }

    public static CloudVideoMetrics start(JavaPlugin plugin) {
        var service = new CloudVideoMetrics();
        Path config = plugin.getDataFolder().toPath().resolveSibling("bStats").resolve("config.yml");
        String version = plugin.getDescription().getVersion();
        service.scheduleInitialization(config, version);
        return service;
    }

    private synchronized void scheduleInitialization(Path config, String version) {
        initialization = FoliaScheduler.runAsync(() -> initialize(config, version));
    }

    private void initialize(Path path, String version) {
        try {
            BStatsSettings settings = BStatsSettings.load(path);
            synchronized (this) {
                if (closed || !settings.enabled()) return;
                metrics = new MetricsBase("bukkit", settings.serverUuid(), SERVICE_ID, true,
                        builder -> {
                            builder.appendField("playerAmount", Bukkit.getOnlinePlayers().size());
                            builder.appendField("onlineMode", Bukkit.getOnlineMode() ? 1 : 0);
                            builder.appendField("bukkitVersion", Bukkit.getVersion());
                            builder.appendField("bukkitName", Bukkit.getName());
                            builder.appendField("javaVersion", System.getProperty("java.version"));
                            builder.appendField("osName", System.getProperty("os.name"));
                            builder.appendField("osArch", System.getProperty("os.arch"));
                            builder.appendField("osVersion", System.getProperty("os.version"));
                            builder.appendField("coreCount", Runtime.getRuntime().availableProcessors());
                        },
                        builder -> builder.appendField("pluginVersion", version),
                        this::scheduleSample, this::isOpen,
                        (message, error) -> VideoPlayerMain.LOGGER.warn("bStats 上报失败：{}", error.toString()),
                        VideoPlayerMain.LOGGER::info,
                        settings.logErrors(), settings.logSentData(), settings.logResponse(),
                        // Paper/Folia 将运行库隔离到插件的类加载器，无需修改 JVM 的全局属性。
                        true);
                VideoPlayerMain.LOGGER.info("bStats 采样已启用，项目 ID {}", SERVICE_ID);
            }
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException | RuntimeException | LinkageError failure) {
            if (isOpen()) VideoPlayerMain.LOGGER.warn("无法启用 bStats 采样：{}", failure.toString());
        } finally {
            synchronized (this) {
                initialization = FoliaScheduler.TaskHandle.NONE;
            }
        }
    }

    private synchronized boolean isOpen() {
        return !closed;
    }

    private synchronized void scheduleSample(Runnable submit) {
        if (closed || sample != FoliaScheduler.TaskHandle.NONE) return;
        // 仅在全局调度器读取服务端汇总数据，HTTP 由 bStats 自己的线程执行。
        sample = FoliaScheduler.runGlobal(() -> collect(submit));
    }

    private synchronized void collect(Runnable submit) {
        sample = FoliaScheduler.TaskHandle.NONE;
        if (!closed) submit.run();
    }

    @Override
    public synchronized void close() {
        closed = true;
        initialization.cancel();
        initialization = FoliaScheduler.TaskHandle.NONE;
        sample.cancel();
        sample = FoliaScheduler.TaskHandle.NONE;
        if (metrics != null) {
            metrics.shutdown();
            metrics = null;
        }
    }
}
