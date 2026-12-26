package com.github.squi2rel.vp.lib.dominion;

import cn.lunadeer.dominion.api.dtos.flag.Flags;
import cn.lunadeer.dominion.api.dtos.flag.PriFlag;
import com.github.squi2rel.vp.permission.VideoPermissionAction;
import com.github.squi2rel.vp.permission.VideoPermissionNodes;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** 稳定标识供命令与配置使用，展示名称沿用 Residence 中文旗帜。 */
final class CloudVideoFlags {
    private CloudVideoFlags() {}

    static String id(VideoPermissionAction action) {
        return "cloudvideo_" + action.name().toLowerCase(Locale.ROOT);
    }

    static boolean visitorDefault(VideoPermissionAction action) {
        return switch (action) {
            case OPEN_MENU, PLAY, VOTE_SKIP, SYNC, AUTO_SYNC -> true;
            default -> false;
        };
    }

    static Map<VideoPermissionAction, PriFlag> register(JavaPlugin plugin) {
        var flags = new EnumMap<VideoPermissionAction, PriFlag>(VideoPermissionAction.class);
        for (var action : VideoPermissionAction.values()) {
            String key = id(action);
            PriFlag flag = Flags.getPreFlag(key);
            if (flag == null) {
                String name = VideoPermissionNodes.displayName(action);
                var proposed = new PriFlag(key, name, "允许在本领地内使用「" + name + "」",
                        visitorDefault(action), true, material(action));
                if (!Flags.registerPriFlag(plugin, proposed)) throw new IllegalStateException("无法注册 " + key);
                flag = Flags.getPreFlag(key);
            }
            if (flag == null) throw new IllegalStateException("未找到 " + key);
            flags.put(action, flag);
        }
        return Map.copyOf(flags);
    }

    private static Material material(VideoPermissionAction action) {
        return switch (action) {
            case PLAY -> Material.JUKEBOX;
            case SEEK, SYNC, AUTO_SYNC -> Material.CLOCK;
            case VOTE_SKIP, FORCE_SKIP, SET_SKIP_PERCENT -> Material.REPEATER;
            case CREATE_AREA, REMOVE_AREA -> Material.MAP;
            case CREATE_SCREEN, REMOVE_SCREEN, UPDATE_SCREEN -> Material.PAINTING;
            case SET_UV, SET_SCALE -> Material.SHEARS;
            case SET_METADATA, SET_IDLE_PLAY -> Material.COMPARATOR;
            case OPEN_MENU -> Material.BOOK;
        };
    }
}
