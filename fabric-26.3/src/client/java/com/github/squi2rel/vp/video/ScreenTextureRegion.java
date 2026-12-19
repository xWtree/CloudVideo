package com.github.squi2rel.vp.video;

import net.minecraft.resources.Identifier;

record ScreenTextureRegion(float left, float top, float width, float height) {
    static final ScreenTextureRegion FULL = new ScreenTextureRegion(0f, 0f, 1f, 1f);
    static final Identifier RECORD_TEXTURE = Identifier.fromNamespaceAndPath("cloudvideo", "textures/world/record.png");
    static final int RECORD_WIDTH = 384;
    static final int RECORD_HEIGHT = 216;
    private static final int GRID = 6;
    private static final int FRAME_MILLISECONDS = 50;
    private static final ScreenTextureRegion[] RECORD_FRAMES = new ScreenTextureRegion[GRID * GRID];

    static {
        for (int i = 0; i < RECORD_FRAMES.length; i++) {
            // 留出半个像素，防止位于帧边缘的 UV 采样到相邻帧。
            RECORD_FRAMES[i] = new ScreenTextureRegion(
                    (i % GRID + 0.5f / RECORD_WIDTH) / GRID,
                    (i / GRID + 0.5f / RECORD_HEIGHT) / GRID,
                    (1f - 1f / RECORD_WIDTH) / GRID,
                    (1f - 1f / RECORD_HEIGHT) / GRID);
        }
    }

    static ScreenTextureRegion recordAt(long progressMs) {
        int frame = (int) (Math.max(0L, progressMs) / FRAME_MILLISECONDS % RECORD_FRAMES.length);
        return RECORD_FRAMES[frame];
    }

    static int blendAt(long progressMs) {
        return (int) (Math.max(0, progressMs) % FRAME_MILLISECONDS * 255 / FRAME_MILLISECONDS);
    }

    float u(float u) {
        return this == FULL ? u : left + Math.clamp(u, 0f, 1f) * width;
    }

    float v(float v) {
        return this == FULL ? v : top + Math.clamp(v, 0f, 1f) * height;
    }
}
