package com.github.squi2rel.vp.provider.paper;

import com.github.squi2rel.vp.VideoPlayerPaperPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaperBiliBiliConfigTest {
    @Test
    void loadsOptionalCookieWithoutChangingOtherSettings() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("bilibili.cookie", " SESSDATA=test; bili_jct=csrf; buvid3=own ");
        config.set("native.download-proxy", "http://127.0.0.1:8888");
        assertEquals("SESSDATA=test; bili_jct=csrf; buvid3=own", PaperBiliBiliConfig.load(config).cookie());
        assertEquals("http://127.0.0.1:8888", config.getString("native.download-proxy"));
    }

    @Test
    void rejectsHeaderInjectionWrongFormatAndOversizedValues() {
        assertEquals("", PaperBiliBiliConfig.validateCookie("SESSDATA=test\r\nOther: value"));
        assertEquals("", PaperBiliBiliConfig.validateCookie("Cookie: SESSDATA=test"));
        assertEquals("", PaperBiliBiliConfig.validateCookie("Netscape HTTP Cookie File"));
        assertEquals("", PaperBiliBiliConfig.validateCookie("SESSDATA=" + "x".repeat(16_384)));
        assertEquals("", PaperBiliBiliConfig.validateCookie(null));
    }

    @Test
    void addsTheMissingKeyWithDefaultCommentsAndPreservesExistingValues() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("native.backend", "mpv");
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("bilibili.cookie", "");
        defaults.setComments("bilibili.cookie", List.of("单行认证 Cookie，空字符串禁用。"));
        config.setDefaults(defaults);
        VideoPlayerPaperPlugin plugin = mock(VideoPlayerPaperPlugin.class);
        when(plugin.getConfig()).thenReturn(config);
        assertEquals("", PaperBiliBiliConfig.load(plugin).cookie());
        assertEquals("mpv", config.getString("native.backend"));
        assertEquals(List.of("单行认证 Cookie，空字符串禁用。"), config.getComments("bilibili.cookie"));
        verify(plugin).saveConfig();
        PaperBiliBiliConfig.load(plugin);
        verify(plugin, times(1)).saveConfig();
    }
}
