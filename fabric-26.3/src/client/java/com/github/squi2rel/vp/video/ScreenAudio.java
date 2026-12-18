package com.github.squi2rel.vp.video;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

/** 在客户端按屏幕位置计算音量与声像。 */
public final class ScreenAudio {
    public enum Mode {
        SCREEN, STEREO, UNDERWATER, DIALOGUE, BASS, ROOM;

        public static Mode from(String name) {
            if (name == null) return SCREEN;
            try {
                return valueOf(name);
            } catch (IllegalArgumentException invalid) {
                return SCREEN;
            }
        }
    }

    private ScreenAudio() {}

    static void update(VideoPlayer player, ClientVideoScreen screen, Mode mode) {
        if (mode == Mode.STEREO) {
            player.applySpatialAudio(1.0, 0, mode);
            return;
        }
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        if (!camera.isInitialized()) return;
        var vertices = screen.vertices;
        double x = 0, y = 0, z = 0;
        if (screen.surface == ScreenSurface.SPHERE_360) {
            x = screen.sphereCenter.x;
            y = screen.sphereCenter.y;
            z = screen.sphereCenter.z;
        } else if (!vertices.isEmpty()) {
            for (var vertex : vertices) {
                x += vertex.x;
                y += vertex.y;
                z += vertex.z;
            }
            x /= vertices.size();
            y /= vertices.size();
            z /= vertices.size();
        } else return;
        var position = camera.position();
        double dx = x - position.x;
        double dy = y - position.y;
        double dz = z - position.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double gain = 1 - Math.clamp((distance - 5) / 59, 0.0, 1.0);
        var left = camera.leftVector();
        double pan = -(dx * left.x() + dy * left.y() + dz * left.z()) / Math.max(1.0, distance);
        // 量化声像，避免移动相机时每帧重建 MPV 音频滤镜。
        int balance = (int) Math.round(Math.clamp(pan, -1.0, 1.0) * 4);
        player.applySpatialAudio(gain * gain, balance, mode);
    }
}
