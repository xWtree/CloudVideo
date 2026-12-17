package com.github.squi2rel.vp.provider.paper;

import org.bukkit.configuration.file.FileConfiguration;
import com.github.squi2rel.vp.VideoPlayerPaperPlugin;
import com.github.squi2rel.vp.VideoPlayerMain;
import java.util.ResourceBundle;

/** 只负责 B站服务端配置；不执行网络请求，不输出认证值。 */
public final class PaperBiliBiliConfig {
    private final String cookie;

    private PaperBiliBiliConfig(String cookie) {
        this.cookie = cookie;
    }

    public static PaperBiliBiliConfig load(FileConfiguration config) {
        String raw = config.getString("bilibili.cookie", "");
        String cookie = validateCookie(raw);
        if (raw != null && !raw.isBlank() && cookie.isEmpty()) {
            VideoPlayerMain.LOGGER.warn(ResourceBundle.getBundle("assets.videoplayer.bilibili-messages").getString("invalid_cookie"));
        }
        return new PaperBiliBiliConfig(cookie);
    }

    public static PaperBiliBiliConfig load(VideoPlayerPaperPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        if (!config.isSet("bilibili.cookie")) {
            config.set("bilibili.cookie", "");
            if (config.getDefaults() != null) {
                config.setComments("bilibili.cookie", config.getDefaults().getComments("bilibili.cookie"));
            }
            plugin.saveConfig();
        }
        return load(config);
    }

    public String cookie() {
        return cookie;
    }

    static String validateCookie(String raw) {
        String cookie = raw == null ? "" : raw.trim();
        if (cookie.length() > 16_384 || cookie.chars().anyMatch(c -> c < 32 || c >= 127)
                || cookie.regionMatches(true, 0, "Cookie:", 0, 7)) return "";
        // 配置错误时禁用该值，避免把无效头或错误格式当成网络故障；不记录原文。
        for (String part : cookie.split(";")) {
            if (!part.isBlank() && part.trim().indexOf('=') <= 0) return "";
        }
        return cookie;
    }
}
