package com.github.squi2rel.vp.creation;

import com.mojang.blaze3d.platform.NativeImage;

/** 提取浏览图所用的四块色样。只在封面解码时执行，色带的位置由着色器实时计算。 */
final class MusicBackdrop {
    private MusicBackdrop() {}

    static NativeImage fromCover(NativeImage cover) {
        var palette = new NativeImage(4, 1, false);
        palette.setPixel(0, 0, sample(cover, .08f, .018f));
        palette.setPixel(1, 0, sample(cover, .25f, .24f));
        palette.setPixel(2, 0, sample(cover, .43f, .445f));
        palette.setPixel(3, 0, sample(cover, .12f, .88f));
        return palette;
    }

    private static int sample(NativeImage image, float x, float y) {
        int side = Math.min(image.getWidth(), image.getHeight());
        int left = (image.getWidth() - side) / 2 + (int) (side * x);
        int top = (image.getHeight() - side) / 2 + (int) (side * y);
        int size = Math.max(1, Math.round(side / 31f));
        int r = 0, g = 0, b = 0;
        for (int j = 0; j < size; j++) {
            for (int i = 0; i < size; i++) {
                int color = image.getPixel(left + i, top + j);
                r += color >>> 16 & 255;
                g += color >>> 8 & 255;
                b += color & 255;
            }
        }
        int count = size * size;
        return 0xFF000000 | (r / count) << 16 | (g / count) << 8 | b / count;
    }

    /** 原图中心裁成正方形，圆角只处理四个角的像素。返回新图时由调用者释放原图。 */
    static NativeImage squareArt(NativeImage image) {
        int side = Math.min(image.getWidth(), image.getHeight());
        NativeImage art = image;
        if (image.getWidth() != image.getHeight()) {
            art = new NativeImage(side, side, false);
            int left = (image.getWidth() - side) / 2;
            int top = (image.getHeight() - side) / 2;
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) art.setPixel(x, y, image.getPixel(left + x, top + y));
            }
        }
        float radius = side * (1.05f / 33.8f);
        for (int y = 0; y < radius; y++) {
            for (int x = 0; x < radius; x++) {
                float opacity = Math.clamp(radius + .5f - (float) Math.hypot(radius - x - .5f, radius - y - .5f), 0f, 1f);
                if (opacity < 1f) {
                    mask(art, x, y, opacity);
                    mask(art, side - 1 - x, y, opacity);
                    mask(art, x, side - 1 - y, opacity);
                    mask(art, side - 1 - x, side - 1 - y, opacity);
                }
            }
        }
        return art;
    }

    private static void mask(NativeImage art, int x, int y, float opacity) {
        int pixel = art.getPixel(x, y);
        art.setPixel(x, y, Math.round((pixel >>> 24) * opacity) << 24 | pixel & 0xFFFFFF);
    }
}
