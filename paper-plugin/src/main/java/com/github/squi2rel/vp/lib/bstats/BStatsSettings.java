package com.github.squi2rel.vp.lib.bstats;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

record BStatsSettings(boolean enabled, String serverUuid, boolean logErrors, boolean logSentData, boolean logResponse) {
    static BStatsSettings load(Path path) throws IOException, InvalidConfigurationException {
        if (Files.notExists(path)) createDefault(path);
        var yaml = new YamlConfiguration();
        yaml.load(path.toFile());
        if (!yaml.getBoolean("enabled", true)) return new BStatsSettings(false, "", false, false, false);

        String uuid = yaml.getString("serverUuid");
        if (uuid == null || uuid.isBlank()) throw new InvalidConfigurationException("共享配置缺少 serverUuid");
        return new BStatsSettings(true, uuid,
                yaml.getBoolean("logFailedRequests", false),
                yaml.getBoolean("logSentData", false),
                yaml.getBoolean("logResponseStatusText", false));
    }

    private static void createDefault(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        try {
            Files.writeString(path, """
                    # bStats 全局配置。支持 bStats 的插件共享此文件，修改后重启服务端。
                    # 是否允许上报服务器基础统计。true 启用，false 关闭。
                    enabled: true
                    # 自动生成的服务器 UUID，用于区分服务器实例。
                    serverUuid: %s
                    # 是否记录失败的上报请求。true 记录，false 不记录。
                    logFailedRequests: false
                    # 是否在控制台打印上报数据。true 打印，false 不打印。
                    logSentData: false
                    # 是否在控制台打印 bStats 响应。true 打印，false 不打印。
                    logResponseStatusText: false
                    """.formatted(UUID.randomUUID()), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (FileAlreadyExistsException ignored) {
            // 其他插件先创建了共享配置，后续读取已有文件。
        }
    }
}
