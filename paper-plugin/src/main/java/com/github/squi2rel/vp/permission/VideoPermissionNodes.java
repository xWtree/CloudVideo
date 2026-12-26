package com.github.squi2rel.vp.permission;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public final class VideoPermissionNodes {
    private VideoPermissionNodes() {
    }

    static String current(VideoPermissionAction action) {
        return "videoplayer.action." + action.name().toLowerCase(Locale.ROOT);
    }

    static List<String> legacy(VideoPermissionAction action) {
        return switch (action) {
            case PLAY -> List.of("videoplayer.screen.request");
            case SEEK, SYNC, AUTO_SYNC -> List.of("videoplayer.screen.sync");
            case VOTE_SKIP -> List.of("videoplayer.screen.skip");
            case FORCE_SKIP -> List.of("videoplayer.screen.forceskip");
            case SET_SKIP_PERCENT -> List.of("videoplayer.screen.skippercent");
            case CREATE_AREA -> List.of("videoplayer.area.create");
            case REMOVE_AREA -> List.of("videoplayer.area.remove");
            case CREATE_SCREEN, UPDATE_SCREEN -> List.of("videoplayer.screen.create");
            case REMOVE_SCREEN -> List.of("videoplayer.screen.remove");
            case SET_UV -> List.of("videoplayer.screen.slice");
            case SET_SCALE -> List.of("videoplayer.screen.setscale");
            case SET_METADATA -> List.of("videoplayer.screen.setmeta");
            case SET_IDLE_PLAY -> List.of("videoplayer.screen.idleplay");
            case OPEN_MENU -> List.of("videoplayer.screen.openmenu");
        };
    }

    static List<String> residenceFlags() {
        return java.util.Arrays.stream(VideoPermissionAction.values()).map(VideoPermissionNodes::residenceFlag).toList();
    }

    static String residenceFlag(VideoPermissionAction action) {
        return displayName(action);
    }

    public static String displayName(VideoPermissionAction action) {
        return "云视频" + switch (action) {
            case PLAY -> "点播";
            case SEEK -> "调整进度";
            case SYNC -> "同步进度";
            case VOTE_SKIP -> "投票跳过";
            case FORCE_SKIP -> "强制跳过";
            case SET_SKIP_PERCENT -> "设置跳过比例";
            case CREATE_AREA -> "创建观影区";
            case REMOVE_AREA -> "删除观影区";
            case CREATE_SCREEN -> "创建屏幕";
            case REMOVE_SCREEN -> "删除屏幕";
            case UPDATE_SCREEN -> "调整屏幕";
            case SET_UV -> "裁切画面";
            case SET_SCALE -> "缩放画面";
            case SET_METADATA -> "修改屏幕设置";
            case SET_IDLE_PLAY -> "设置待机播放";
            case AUTO_SYNC -> "自动同步";
            case OPEN_MENU -> "打开菜单";
        };
    }

    static List<String> residenceRefreshFlags() {
        LinkedHashSet<String> flags = new LinkedHashSet<>();
        for (VideoPermissionAction action : VideoPermissionAction.values()) {
            flags.add(residenceFlag(action));
            flags.add(current(action));
            flags.addAll(legacy(action));
        }
        return List.copyOf(flags);
    }
}
