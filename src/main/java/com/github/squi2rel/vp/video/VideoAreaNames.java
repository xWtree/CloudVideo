package com.github.squi2rel.vp.video;

import java.util.Set;

public final class VideoAreaNames {
    private VideoAreaNames() {
    }

    public static String uniqueId(String title, Set<String> used) {
        if (!used.contains(title)) return title;
        int length = title.codePointCount(0, title.length());
        for (int number = 2; ; number++) {
            String suffix = " #" + number;
            int prefix = title.offsetByCodePoints(0, Math.min(length, VideoScreen.MAX_NAME_LENGTH - suffix.length()));
            String candidate = title.substring(0, prefix) + suffix;
            if (!used.contains(candidate)) return candidate;
        }
    }
}
