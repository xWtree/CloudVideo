package com.github.squi2rel.vp.video;

/** 播放画面和准星操作共用坐标。3:2 为 384×256，宽屏扩展左右留白，封面和黑胶保持等比。 */
public record MusicLayout(int textureWidth, int textureHeight) {
    public static MusicLayout of(ClientVideoScreen screen) {
        var geometry = screen.geometry();
        float[] bounds = geometry.contentBounds(0, 0, 1, 1, true, 1, 1, 0, 0);
        float du = Math.abs(screen.u2 - screen.u1), dv = Math.abs(screen.v2 - screen.v1);
        float aspect = (bounds[1] - bounds[0]) / Math.max(.001f, bounds[3] - bounds[2]);
        if (du > .001f && dv > .001f) aspect *= dv / du;
        if (!screen.fill && screen.scaleX > 0 && screen.scaleY > 0) aspect *= screen.scaleX / screen.scaleY;
        aspect = Math.clamp(aspect, .25f, 6f);
        return aspect >= 1.5f ? new MusicLayout(Math.round(256 * aspect), 256)
                : new MusicLayout(384, Math.round(384 / aspect));
    }

    public float centerX() { return textureWidth * .5f; }
    public float centerY() { return textureHeight * .5f; }
    public float textX() { return centerX() + 19.97f; }
    public float textWidth() { return Math.min(232f, centerX() - 30); }
    public float coverLeft() { return centerX() - 164.35f - Math.min(30f, (textureWidth - 384) * .17f); }
    public float coverTop() { return centerY() - 75.01f; }
    public float lyricsY() { return centerY() + 7.68f; }
    public float controlsY() { return centerY() + 105.5f; }
    public float progressY() { return centerY() + 84.9f; }
    public float inset() { return Math.max(textureWidth * .0725f, centerX() - 254f); }
    public float trackLeft() { return inset() + 16.75f; }
    public float trackRight() { return textureWidth - trackLeft(); }
    public static final float SKIP_OFFSET = 23.6f;
    public static final float COVER = 129.79f;
    public static final float DISC = 119.04f;
}
