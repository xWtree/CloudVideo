package com.github.squi2rel.mcng.fabric.client;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLMouse;

/** 26.3 使用 SDL 光标；所有调用均在客户端渲染线程。 */
public final class GraphCursorManager {
    private static final Map<CursorKind, Long> CURSORS = new EnumMap<>(CursorKind.class);
    private static CursorKind currentKind = CursorKind.DEFAULT;

    private GraphCursorManager() {
    }

    static void apply(CursorKind kind) {
        CursorKind next = kind == null ? CursorKind.DEFAULT : kind;
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null || client.mouseHandler == null
                || client.mouseHandler.isMouseGrabbed() || next == currentKind) return;
        long cursor = next == CursorKind.DEFAULT ? SDLMouse.SDL_GetDefaultCursor()
                : CURSORS.computeIfAbsent(next, value -> SDLMouse.SDL_CreateSystemCursor(value.shape));
        if (cursor != 0L && SDLMouse.SDL_SetCursor(cursor)) currentKind = next;
    }

    static void reset() {
        apply(CursorKind.DEFAULT);
    }

    /** 客户端停止时恢复默认指针并释放本模块创建的全部光标。 */
    public static void shutdown() {
        if (CURSORS.isEmpty()) return;
        SDLMouse.SDL_SetCursor(SDLMouse.SDL_GetDefaultCursor());
        for (long cursor : CURSORS.values()) {
            if (cursor != 0L) SDLMouse.SDL_DestroyCursor(cursor);
        }
        CURSORS.clear();
        currentKind = CursorKind.DEFAULT;
    }

    static CursorKind forResizeDirection(ResizeDirection direction) {
        if (direction == null) return CursorKind.DEFAULT;
        return switch (direction) {
            case LEFT, RIGHT -> CursorKind.RESIZE_EW;
            case TOP, BOTTOM -> CursorKind.RESIZE_NS;
            case TOP_LEFT, BOTTOM_RIGHT -> CursorKind.RESIZE_NWSE;
            case TOP_RIGHT, BOTTOM_LEFT -> CursorKind.RESIZE_NESW;
        };
    }

    enum CursorKind {
        DEFAULT(SDLMouse.SDL_SYSTEM_CURSOR_DEFAULT),
        TEXT(SDLMouse.SDL_SYSTEM_CURSOR_TEXT),
        GRAB(SDLMouse.SDL_SYSTEM_CURSOR_POINTER),
        RESIZE_EW(SDLMouse.SDL_SYSTEM_CURSOR_EW_RESIZE),
        RESIZE_NS(SDLMouse.SDL_SYSTEM_CURSOR_NS_RESIZE),
        RESIZE_NWSE(SDLMouse.SDL_SYSTEM_CURSOR_NWSE_RESIZE),
        RESIZE_NESW(SDLMouse.SDL_SYSTEM_CURSOR_NESW_RESIZE);

        private final int shape;

        CursorKind(int shape) {
            this.shape = shape;
        }
    }
}
