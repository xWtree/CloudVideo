package com.github.squi2rel.vp.config;

import org.bukkit.plugin.java.JavaPlugin;

public final class ReleaseUpdateConfig {
    private ReleaseUpdateConfig() {
    }

    public static boolean enabled(JavaPlugin plugin) {
        return plugin.getConfig().getBoolean("updates.enabled", true);
    }
}
