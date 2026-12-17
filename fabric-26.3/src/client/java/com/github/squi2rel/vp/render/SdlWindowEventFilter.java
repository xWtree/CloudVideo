package com.github.squi2rel.vp.render;

import org.lwjgl.sdl.SDL_Event;

import static org.lwjgl.sdl.SDLEvents.SDL_EVENT_WINDOW_FIRST;
import static org.lwjgl.sdl.SDLEvents.SDL_EVENT_WINDOW_LAST;
import static org.lwjgl.sdl.SDLVideo.SDL_GetWindowID;

/** 只允许属于游戏主窗口的 SDL 窗口事件进入其处理器。 */
public final class SdlWindowEventFilter {
    private SdlWindowEventFilter() {
    }

    public static boolean isForeignWindowEvent(SDL_Event event, long ownerWindow) {
        int type = event.type();
        // QUIT、显示器变化等全局事件没有窗口归属，不能按 SDL_WindowEvent 读取或过滤。
        if (type < SDL_EVENT_WINDOW_FIRST || type > SDL_EVENT_WINDOW_LAST) return false;
        // MPV 隐藏窗口和销毁后排队的旧事件不能改变游戏窗口尺寸、焦点或关闭状态。
        return event.window().windowID() != SDL_GetWindowID(ownerWindow);
    }
}
