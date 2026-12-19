package com.github.squi2rel.vp.video;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

/** 在客户端按屏幕位置计算音量与声像。 */
public final class ScreenAudio {
    public enum Mode {
        SCREEN("3d", "3D", ""),
        STEREO("2d", "2D", ""),
        UNDERWATER("underwater", "Underwater", "lowpass=f=650"),
        DIALOGUE("dialogue", "Dialogue boost", "highpass=f=100,equalizer=f=2200:t=o:w=1.2:g=4"),
        BASS("bass", "Bass boost", "bass=f=90:g=5"),
        ROOM("room", "Small room", "aecho=0.8:0.85:42|82:0.18|0.11"),
        TREBLE("treble", "Treble boost", "treble=f=4500:g=4"),
        SOFT("soft", "Soft", "highpass=f=45,lowpass=f=5500,treble=f=3500:g=-3"),
        RADIO("radio", "Radio", "highpass=f=250,lowpass=f=3800,acompressor=threshold=0.125:ratio=3"),
        TELEPHONE("telephone", "Telephone", "highpass=f=350,lowpass=f=2700"),
        THEATER("theater", "Theater", "aecho=0.8:0.82:75|150|225:0.20|0.11|0.05"),
        ECHO("echo", "Echo", "aecho=0.8:0.85:180|360:0.28|0.11"),
        NIGHT("night", "Night mode", "acompressor=threshold=0.10:ratio=4:attack=10:release=200"),
        MONO("mono", "Mono", "aformat=channel_layouts=stereo,pan=stereo|FL=0.5*FL+0.5*FR|FR=0.5*FL+0.5*FR");

        private final String label;
        private final String englishLabel;
        private final String filter;

        Mode(String label, String englishLabel, String filter) {
            this.label = label;
            this.englishLabel = englishLabel;
            this.filter = filter;
        }

        public boolean requiresMpv() {
            return !filter.isEmpty();
        }

        public String label() {
            return label;
        }

        public String englishLabel() {
            return englishLabel;
        }

        String filter() {
            return filter;
        }

        public static Mode from(String name) {
            if (name == null) return STEREO;
            try {
                return valueOf(name);
            } catch (IllegalArgumentException invalid) {
                return STEREO;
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
