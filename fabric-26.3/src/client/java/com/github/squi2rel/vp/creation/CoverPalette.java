package com.github.squi2rel.vp.creation;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Mth;

public record CoverPalette(int start, int end) {
    public static final CoverPalette DEFAULT = new CoverPalette(0xFF976382, 0xFF6A6091);

    static CoverPalette extract(NativeImage image) {
        var weights = new float[18];
        var sums = new float[18][3];
        int columns = Math.min(40, image.getWidth());
        int rows = Math.min(40, image.getHeight());
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                int pixel = image.getPixel((2 * x + 1) * image.getWidth() / (2 * columns),
                        (2 * y + 1) * image.getHeight() / (2 * rows));
                int r = pixel >> 16 & 255, g = pixel >> 8 & 255, b = pixel & 255;
                int high = Math.max(r, Math.max(g, b)), low = Math.min(r, Math.min(g, b));
                int chroma = high - low;
                if ((pixel >>> 24) < 200 || chroma < 12 || high + low < 64 || high + low > 472) continue;
                float hue = high == r ? (g - b) / (float) chroma
                        : high == g ? 2 + (b - r) / (float) chroma : 4 + (r - g) / (float) chroma;
                int bin = (int) (((hue + 6) % 6) * 3);
                float weight = .35f + chroma / 255f;
                weights[bin] += weight;
                sums[bin][0] += r * weight;
                sums[bin][1] += g * weight;
                sums[bin][2] += b * weight;
            }
        }
        int first = 0;
        for (int i = 1; i < weights.length; i++) if (weights[i] > weights[first]) first = i;
        if (weights[first] == 0) return DEFAULT;
        int second = -1;
        for (int i = 0; i < weights.length; i++) {
            int distance = Math.abs(first - i);
            if (Math.min(distance, weights.length - distance) >= 2 && weights[i] >= weights[first] * .1f
                    && (second < 0 || weights[i] > weights[second])) second = i;
        }
        int start = color(sums[first], weights[first]);
        int end = second < 0 ? mix(start, 0xFF52679B, .25f) : color(sums[second], weights[second]);
        return new CoverPalette(start, end);
    }

    private static int color(float[] sums, float weight) {
        float r = sums[0] / weight, g = sums[1] / weight, b = sums[2] / weight;
        float lo = 0, hi = 1;
        // 将封面色调整到白底可读的范围，并保留原来的色相。
        int ink = pack(r, g, b);
        int anchor = luminance(ink) > .185 ? 0xFF1C1923 : 0xFFF5F2F6;
        for (int i = 0; i < 12; i++) {
            float fraction = (lo + hi) * .5f;
            if ((luminance(mix(ink, anchor, fraction)) > .185) == (anchor == 0xFF1C1923)) lo = fraction;
            else hi = fraction;
        }
        return mix(ink, anchor, hi);
    }

    public static int mix(int start, int end, float fraction) {
        return pack(Mth.lerp(fraction, start >> 16 & 255, end >> 16 & 255),
                Mth.lerp(fraction, start >> 8 & 255, end >> 8 & 255), Mth.lerp(fraction, start & 255, end & 255));
    }

    private static int pack(float r, float g, float b) {
        return 0xFF000000 | Math.round(r) << 16 | Math.round(g) << 8 | Math.round(b);
    }

    private static double luminance(int color) {
        return .2126 * linear(color >> 16 & 255) + .7152 * linear(color >> 8 & 255) + .0722 * linear(color & 255);
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return value <= .04045 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
    }
}
