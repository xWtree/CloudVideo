package com.github.squi2rel.vp;

import com.github.squi2rel.vp.FoliaScheduler.TaskHandle;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

// 只在 Folia 分支加载，避免 Bukkit 校验类时解析 Paper 调度接口。
final class FoliaTasks {
    private FoliaTasks() {}

    static void cancel(Plugin plugin) {
        Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
        Bukkit.getAsyncScheduler().cancelTasks(plugin);
    }

    static org.bukkit.World world(org.bukkit.NamespacedKey key) {
        return Bukkit.getWorld(key);
    }

    static boolean owns(Entity entity) {
        return Bukkit.isOwnedByCurrentRegion(entity);
    }

    static TaskHandle runGlobal(Plugin plugin, Runnable runnable) {
        ScheduledTask task = Bukkit.getGlobalRegionScheduler().run(plugin, ignored -> runnable.run());
        return task::cancel;
    }

    static TaskHandle runGlobalDelayed(Plugin plugin, Runnable runnable, long delay) {
        ScheduledTask task = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, ignored -> runnable.run(), delay);
        return task::cancel;
    }

    static TaskHandle runGlobalFixedRate(Plugin plugin, Runnable runnable, long initialDelay, long period) {
        ScheduledTask task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, ignored -> runnable.run(), initialDelay, period);
        return task::cancel;
    }

    static TaskHandle runAsync(Plugin plugin, Runnable runnable) {
        ScheduledTask task = Bukkit.getAsyncScheduler().runNow(plugin, ignored -> runnable.run());
        return task::cancel;
    }

    static TaskHandle runAtRegionDelayed(Plugin plugin, Location location, Runnable runnable, long delay) {
        ScheduledTask task = Bukkit.getRegionScheduler().runDelayed(plugin, location, ignored -> runnable.run(), delay);
        return task == null ? TaskHandle.NONE : task::cancel;
    }

    static TaskHandle runAtRegionFixedRate(Plugin plugin, Location location, Runnable runnable, long initialDelay, long period) {
        ScheduledTask task = Bukkit.getRegionScheduler().runAtFixedRate(
                plugin,
                location,
                ignored -> runnable.run(),
                initialDelay,
                period
        );
        return task == null ? TaskHandle.NONE : task::cancel;
    }

    static TaskHandle runAtEntityDelayed(Plugin plugin, Entity entity, Runnable runnable, Runnable retired, long delay) {
        ScheduledTask task = entity.getScheduler().runDelayed(plugin, ignored -> runnable.run(), retired, delay);
        return task == null ? TaskHandle.NONE : task::cancel;
    }

    static TaskHandle runAtEntityFixedRate(Plugin plugin, Entity entity, Runnable runnable, Runnable retired, long initialDelay, long period) {
        ScheduledTask task = entity.getScheduler().runAtFixedRate(plugin, ignored -> runnable.run(), retired, initialDelay, period);
        return task == null ? TaskHandle.NONE : task::cancel;
    }
}
