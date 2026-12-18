package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.i18n.TranslatableIllegalArgumentException;
import com.github.squi2rel.vp.i18n.VpTranslation;

import java.util.Locale;

public enum PlaybackMode {
    SEQUENTIAL("Sequential"),
    REPEAT_ONE("Repeat one"),
    REPEAT_ALL("Repeat queue"),
    SHUFFLE("Shuffle");

    private static final PlaybackMode[] OPTIONS = values();
    private final String fallback;

    PlaybackMode(String fallback) {
        this.fallback = fallback;
    }

    public static PlaybackMode read(ScreenMetadata metadata) {
        if (metadata == null) return SEQUENTIAL;
        try {
            return valueOf(metadata.getString(ScreenMetadata.KEY_PLAYBACK_MODE, SEQUENTIAL.name()));
        } catch (IllegalArgumentException ignored) {
            return SEQUENTIAL;
        }
    }

    public static void validate(MetaValue value) {
        if (value != null && value.type == MetaType.STRING) {
            for (var mode : OPTIONS) {
                if (mode.name().equals(value.stringValue(""))) return;
            }
        }
        throw new TranslatableIllegalArgumentException(VpTranslation.of(
                "error.videoplayer.playback_mode_invalid", "Invalid playback mode"));
    }

    public VpTranslation translation() {
        return VpTranslation.of("cloudvideo.playback_mode." + name().toLowerCase(Locale.ROOT), fallback);
    }
}
