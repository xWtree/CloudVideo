package com.github.squi2rel.vp.creation;

import com.mojang.blaze3d.platform.NativeImage;

final class MusicBackdrop {
    private static final int WIDTH = 96;
    private static final int HEIGHT = 54;
    private static final int[] WEIGHTS = {1, 4, 7, 10, 12, 13, 12, 10, 7, 4, 1};
    private static final int WEIGHT_SUM = 81;

    private MusicBackdrop() {}

    static NativeImage fromCover(NativeImage cover) {
        int gridWidth = 32, gridHeight = 18;
        int[] sampled = new int[gridWidth * gridHeight];
        int[] horizontal = new int[sampled.length];
        double scale = Math.max(gridWidth / (double) cover.getWidth(), gridHeight / (double) cover.getHeight());
        for (int y = 0; y < gridHeight; y++) {
            for (int x = 0; x < gridWidth; x++) {
                double sx = (x + .5 - gridWidth * .5) / scale + cover.getWidth() * .5;
                double sy = (y + .5 - gridHeight * .5) / scale + cover.getHeight() * .5;
                sampled[y * gridWidth + x] = cover.getPixel((int) sx, (int) sy);
            }
        }
        for (int y = 0; y < gridHeight; y++) {
            for (int x = 0; x < gridWidth; x++) {
                horizontal[y * gridWidth + x] = blur(sampled, y * gridWidth, x, 1, gridWidth);
            }
        }
        for (int y = 0; y < gridHeight; y++) {
            for (int x = 0; x < gridWidth; x++) {
                sampled[y * gridWidth + x] = blur(horizontal, x, y, gridWidth, gridHeight);
            }
        }
        var backdrop = new NativeImage(WIDTH, HEIGHT, false);
        for (int y = 0; y < HEIGHT; y++) {
            float v = y / (float) (HEIGHT - 1);
            for (int x = 0; x < WIDTH; x++) {
                float u = x / (float) (WIDTH - 1);
                int source = sample(sampled, gridWidth, gridHeight, u, v);
                float glow = (float) Math.max(0, 1 - Math.hypot((u - .26) * 1.28, (v - .39) * 1.05));
                // 封面在左侧形成柔光，右侧保留足够对比度给歌词。
                float shade = (1 - .28f * v - .24f * u) * (.065f + .28f * glow * glow);
                backdrop.setPixel(x, y, 0xFF000000 | channel(source, 16, shade) << 16
                        | channel(source, 8, shade) << 8 | channel(source, 0, shade));
            }
        }
        return backdrop;
    }

    private static int blur(int[] pixels, int start, int position, int stride, int limit) {
        int red = 0, green = 0, blue = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            int p = pixels[start + Math.clamp(position + i - WEIGHTS.length / 2, 0, limit - 1) * stride];
            red += (p >> 16 & 255) * WEIGHTS[i];
            green += (p >> 8 & 255) * WEIGHTS[i];
            blue += (p & 255) * WEIGHTS[i];
        }
        return 0xFF000000 | (red / WEIGHT_SUM) << 16 | (green / WEIGHT_SUM) << 8 | blue / WEIGHT_SUM;
    }

    private static int sample(int[] pixels, int width, int height, float u, float v) {
        float x = u * (width - 1), y = v * (height - 1);
        int x0 = (int) x, y0 = (int) y;
        int x1 = Math.min(x0 + 1, width - 1), y1 = Math.min(y0 + 1, height - 1);
        return CoverPalette.mix(CoverPalette.mix(pixels[y0 * width + x0], pixels[y0 * width + x1], x - x0),
                CoverPalette.mix(pixels[y1 * width + x0], pixels[y1 * width + x1], x - x0), y - y0);
    }

    private static int channel(int source, int shift, float shade) {
        return Math.round(7 + (source >> shift & 255) * shade);
    }
}
