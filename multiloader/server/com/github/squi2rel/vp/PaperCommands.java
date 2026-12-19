package com.github.squi2rel.vp;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import java.util.Map;

// Bukkit 使用 plugin.yml 的原生命令注册，只有 Paper 系核心需要热重载修复。
final class PaperCommands {
    private PaperCommands() {}

    static Map<String, Command> mappings() {
        return Bukkit.getCommandMap().getKnownCommands();
    }
}
