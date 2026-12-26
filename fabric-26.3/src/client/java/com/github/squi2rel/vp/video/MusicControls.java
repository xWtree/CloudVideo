package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.ClientPacketHandler;
import com.github.squi2rel.vp.ClientPermissionCache;
import com.github.squi2rel.vp.Intersection;
import com.github.squi2rel.vp.creation.VideoCreationEditor;
import com.github.squi2rel.vp.permission.VideoPermissionAction;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;

/** 在右键按下时计算一次命中。镜像屏使用自己的几何和源屏的播放权限。 */
public final class MusicControls {
    private MusicControls() {}

    enum Action { SEEK, RESTART, PAUSE, NEXT }
    record Hit(Action action, float fraction) {}

    public static boolean use(Intersection.Result hit) {
        if (hit == null || !hit.intersects || hit.screen == null || VideoCreationEditor.instance().active()) return false;
        ClientVideoScreen display = hit.screen;
        if (display.surface == ScreenSurface.SPHERE_360 && display.spherePreset) return false;
        ClientVideoScreen source = display.activeMusicScreen();
        if (source == null || !source.player.hasActiveMedia()) return false;
        var control = locate(display, hit.precisePoint);
        if (control == null) return false;
        var player = source.player;
        switch (control.action()) {
            case PAUSE -> {
                if (!player.canPause()) tell("music_unavailable");
                else {
                    boolean pause = !player.isPaused();
                    player.pause(pause);
                    tell(pause ? "music_paused" : "music_resumed");
                }
            }
            case NEXT -> {
                if (source.infos.size() < 2) tell("music_no_next");
                else ClientPacketHandler.skip(source, ClientPermissionCache.allowedForScreen(VideoPermissionAction.FORCE_SKIP, source));
            }
            case SEEK, RESTART -> {
                var info = source.currentPlaybackInfo();
                long duration = player.getTotalProgress();
                if (duration <= 0 && info != null) duration = info.durationMs();
                if (info == null || !info.seekable() || !player.canSetProgress() || duration <= 0) tell("music_unavailable");
                else ClientPacketHandler.seek(source, Math.round((duration - 1) * (double) control.fraction()), result -> {
                    if (control.action() == Action.RESTART && !ClientPacketHandler.failed(result)) tell("music_restart");
                });
            }
        }
        return true;
    }

    private static void tell(String key) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable("cloudvideo." + key));
    }

    static Hit locate(ClientVideoScreen screen, Vector3d worldPoint) {
        var layout = MusicLayout.of(screen);
        var geo = screen.geometry();
        var local = new Vector3f(geo.relativeOrigin(worldPoint.x, worldPoint.y, worldPoint.z)).negate();
        var vertices = geo.localVertices();
        var mapping = screen.fill && screen.metadata != null ? screen.metadata.getFloatArray(ScreenMetadata.KEY_MAPPING_UVS) : null;
        boolean mapped = mapping != null && mapping.length == vertices.size() * 2;
        int[] triangles = geo.triangleIndices();
        for (int i = 0; i < triangles.length; i += 3) {
            int a = triangles[i], b = triangles[i + 1], c = triangles[i + 2];
            var origin = vertices.get(a);
            var ab = new Vector3f(vertices.get(b)).sub(origin);
            var ac = new Vector3f(vertices.get(c)).sub(origin);
            var ap = new Vector3f(local).sub(origin);
            var normal = new Vector3f(ab).cross(ac);
            float area = normal.lengthSquared();
            if (area < 1e-12f || Math.abs(normal.dot(ap)) > .0005f * Math.sqrt(area)) continue;
            float v = new Vector3f(ap).cross(ac).dot(normal) / area;
            float w = new Vector3f(ab).cross(ap).dot(normal) / area;
            float u = 1 - v - w;
            if (Math.min(u, Math.min(v, w)) < -.0001f) continue;
            Vector2f uv;
            if (mapped) {
                uv = new Vector2f(mapping[2*a]*u + mapping[2*b]*v + mapping[2*c]*w,
                        mapping[2*a+1]*u + mapping[2*b+1]*v + mapping[2*c+1]*w);
            } else {
                var point = new Vector2f(geo.editPoint(a)).mul(u).fma(v, geo.editPoint(b)).fma(w, geo.editPoint(c));
                float[] bounds = geo.contentBounds(screen.u1, screen.v1, screen.u2, screen.v2, screen.fill,
                        screen.scaleX, screen.scaleY, layout.textureWidth(), layout.textureHeight());
                uv = geo.textureCoord(point.x, point.y, bounds, screen.u1, screen.v1, screen.u2, screen.v2);
            }
            return at(layout, uv.x * layout.textureWidth(), uv.y * layout.textureHeight());
        }
        return null;
    }

    static Hit at(MusicLayout layout, float x, float y) {
        if (Math.abs(y - layout.progressY()) <= 5 && x >= layout.trackLeft() - 2 && x <= layout.trackRight() + 2) {
            float ratio = (x - layout.trackLeft()) / (layout.trackRight() - layout.trackLeft());
            return new Hit(Action.SEEK, Math.clamp(ratio, 0, 1));
        }
        if (Math.abs(y - layout.controlsY()) > 9) return null;
        float dx = x - layout.centerX();
        if (Math.abs(dx) <= 9) return new Hit(Action.PAUSE, 0);
        if (Math.abs(dx - MusicLayout.SKIP_OFFSET) <= 8) return new Hit(Action.NEXT, 0);
        if (Math.abs(dx + MusicLayout.SKIP_OFFSET) <= 8) return new Hit(Action.RESTART, 0);
        return null;
    }
}
