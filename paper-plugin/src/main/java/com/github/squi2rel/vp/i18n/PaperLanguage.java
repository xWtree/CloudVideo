package com.github.squi2rel.vp.i18n;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class PaperLanguage implements AutoCloseable {
    private static final String RESOURCE = "lang/zh_CN.yml";
    private final Path file;
    private final Map<String, String> defaults;
    private boolean closed;

    public PaperLanguage(JavaPlugin plugin) {
        file = plugin.getDataFolder().toPath().resolve(RESOURCE);
        try (var input = plugin.getResource(RESOURCE)) {
            if (input == null) throw new IllegalStateException("缺少内置语言文件 " + RESOURCE);
            defaults = read(new InputStreamReader(input, StandardCharsets.UTF_8));
        } catch (IOException | InvalidConfigurationException error) {
            throw new IllegalStateException("无法读取 CloudVideo 内置语言文件", error);
        }
        PaperTexts.install(defaults, Map.of());
        try {
            if (Files.notExists(file)) plugin.saveResource(RESOURCE, false);
            reload();
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException error) {
            plugin.getLogger().warning("无法读取自定义语言，已启用内置中文。 " + error.getMessage());
        }
    }

    public boolean reload() throws IOException, InvalidConfigurationException {
        Map<String, String> overrides;
        try (var input = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            overrides = new HashMap<>(read(input));
        }
        overrides.entrySet().removeIf(entry -> entry.getValue().equals(defaults.get(entry.getKey())));
        synchronized (this) {
            if (closed) return false;
            PaperTexts.install(defaults, overrides);
            return true;
        }
    }

    static Map<String, String> read(Reader input) throws IOException, InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.options().pathSeparator('\0');
        yaml.load(input);
        var result = new HashMap<String, String>();
        for (var entry : yaml.getValues(false).entrySet()) {
            if (!(entry.getValue() instanceof String text)) {
                throw new InvalidConfigurationException("语言键必须是字符串 " + entry.getKey());
            }
            // 提前解析模板，使格式错误的文件无法替换正在使用的语言。
            PaperTexts.render(text, java.util.Collections.nCopies(16, ""));
            result.put(entry.getKey(), text);
        }
        return Map.copyOf(result);
    }

    @Override
    public synchronized void close() {
        closed = true;
        PaperTexts.install(Map.of(), Map.of());
    }
}
