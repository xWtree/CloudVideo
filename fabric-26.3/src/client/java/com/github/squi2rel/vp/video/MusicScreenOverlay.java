package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.VideoPlayerClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.github.squi2rel.vp.creation.CloudVideoCovers;
import com.github.squi2rel.vp.creation.CoverPalette;
import com.github.squi2rel.vp.danmaku.ClientDanmakuRenderer;
import com.github.squi2rel.vp.danmaku.ClientDanmakuRenderer.MusicText;
import com.github.squi2rel.vp.provider.VideoInfo;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Call;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Page;
import com.github.squi2rel.vp.provider.music.CloudMusicCatalog;
import com.github.squi2rel.vp.provider.music.MusicLyrics;
import com.github.squi2rel.vp.render.WorldRenderBatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

final class MusicScreenOverlay {
    static final Identifier RECORD = Identifier.fromNamespaceAndPath("cloudvideo", "textures/world/record-lyrics.png");
    private static final Identifier BACKDROP = Identifier.fromNamespaceAndPath("cloudvideo", "textures/world/music-backdrop.png");
    private static final FontDescription.Resource REGULAR = font("ui");
    private static final FontDescription.Resource SEMIBOLD = font("ui_semibold");
    private static final int LYRICS_X = 208;
    private static final float CENTER = 115.2f;
    // 对应 1920×1080 浏览图中高亮歌词与上下两行的中心位置。
    private static final float SPACING = 14.2f;
    private static final float WRAPPED_LINE_HEIGHT = 11.2f;
    private static final int LYRICS_CACHE_LIMIT = 40;
    private static final float LYRIC_SCALE = .8f;
    private static final float ACTIVE_LYRIC_SCALE = .72f;
    private static final float NEARBY_LYRIC_SCALE = .57f;
    private static final int LYRIC_WIDTH = 154;
    private static final int WHITE = 0xFFEFF4FF;
    private static final int MUTED = 0xFFBDA095;
    private static final int DISTANT = 0xFF9F847A;
    private static final int BRIGHT = 0xFFFFF5EF;
    private static final float[] NO_WAVE = {};

    private final CloudVideoCovers covers = new CloudVideoCovers(1280, true);
    private final LinkedHashMap<TextKey, List<PreparedLine>> textLayouts = new LinkedHashMap<>(LYRICS_CACHE_LIMIT, 0.75f, true);
    private Call<Page> details;
    private CompletableFuture<List<MusicLyrics.Line>> lyricRequest;
    private List<MusicLyrics.Line> lyrics = List.of();
    private URI cover;
    private URI coverFallback;
    private String title = "";
    private String artist = "";
    private boolean instrumental;
    private static final long BACKDROP_FADE_NANOS = 1_400_000_000L;
    private URI previousBackground;
    private URI currentBackground;
    private long fadeStart;

    void open(VideoInfo info) {
        resetTrack();
        keepVisibleCovers();
        title = info.name();
        String url = info.rawPath();
        if (url == null || !CloudMusicCatalog.isMusicLink(url)) return;
        var catalogCall = CloudMusicCatalog.fetch(url, 1, CloudMusicCatalog.isKuGouLink(url));
        details = catalogCall;
        catalogCall.result().whenComplete((page, failure) -> Minecraft.getInstance().execute(() -> {
            if (details != catalogCall) return;
            details = null;
            if (failure != null || page.videos().isEmpty()) return;
            var song = page.videos().getFirst();
            artist = song.author();
            coverFallback = song.cover();
            cover = CloudMusicCatalog.worldCover(coverFallback);
            if (cover == null) return;
            keepVisibleCovers();
        }));
        var request = MusicLyrics.fetch(url);
        lyricRequest = request;
        request.whenComplete((lines, error) -> Minecraft.getInstance().execute(() -> {
            if (lyricRequest != request) return;
            lyricRequest = null;
            if (error == null) {
                lyrics = lines;
                instrumental = MusicLyrics.isInstrumental(lines);
            }
        }));
    }

    long frameTime(long progress) {
        // 预览里的黑胶以 108°/秒旋转，纯音乐以 30°/秒旋转。
        int period = instrumental ? 12_000 : 3_333;
        return Math.max(0, progress) % period * 1_800 / period;
    }

    void draw(PoseStack matrices, WorldRenderBatch consumers, ClientVideoScreen target, long progress, long duration) {
        Identifier art = covers.texture(cover);
        if (art == null) art = covers.texture(coverFallback);
        long rotationTime = frameTime(progress);
        int brightness = Math.clamp(Math.round(VideoPlayerClient.config.brightness * 2.55f), 0, 255);
        int neutralTint = 0xFF000000 | brightness * 0x010101;
        drawBackdrop(matrices, consumers, target, neutralTint);
        List<MusicText> items = new ArrayList<>(16);
        addRight(items, Component.translatable("cloudvideo.now_playing").getString(), 361.2f, 17.6f, 100, .40f, 0xFFC0AAA0);
        var titleKey = new TextKey(title, 144, true, 2);
        boolean longTitle = prepared(titleKey).size() > 1;
        if (!longTitle) {
            addPrepared(items, titleKey, 207.2f, 47.1f, 1.02f, BRIGHT, BRIGHT);
        } else {
            addPrepared(items, new TextKey(title, 200, true, 2), 207.2f, 47.0f, .72f, BRIGHT, BRIGHT);
        }
        add(items, artist, 207.8f, longTitle ? 66.0f : 63.0f, 147, .43f, 0xFFC9AFA3, 0xFFC9AFA3, false, 1);
        if (instrumental) {
            String label = Component.translatableWithFallback("cloudvideo.world_instrumental", "Instrumental").getString();
            add(items, label, LYRICS_X, 114, 145, .91f, BRIGHT, BRIGHT, true, 1);
            String description = Component.translatableWithFallback("cloudvideo.world_instrumental_detail", "Instrumental · No lyrics").getString();
            add(items, description, LYRICS_X, 133, 145, .60f, MUTED, MUTED, false, 1);
        } else if (lyrics.isEmpty()) {
            String status = lyricRequest == null
                    ? Component.translatableWithFallback("cloudvideo.world_lyrics_missing", "Lyrics unavailable").getString()
                    : Component.translatableWithFallback("cloudvideo.world_lyrics_loading", "Loading lyrics…").getString();
            add(items, status, LYRICS_X, CENTER, 147, LYRIC_SCALE, MUTED, MUTED, false, 1);
        } else {
            drawLyrics(items, progress);
        }
        add(items, time(progress), 21.2f, 193.4f, 20, .41f, 0xFFE2C4B7, 0xFFE2C4B7, false, 1);
        addRight(items, duration > 0 ? time(duration) : "–:–", 363.4f, 193.4f, 24, .41f, 0xFFB3998F);
        float fraction = duration > 0 ? Math.clamp(progress / (float) duration, 0, 1) : 0;
        ClientDanmakuRenderer.drawMusicOverlay(consumers, target, ScreenTextureRegion.RECORD_WIDTH,
                ScreenTextureRegion.RECORD_HEIGHT, RECORD, art, items, fraction, wave(progress), rotationTime,
                !instrumental && MusicLyrics.currentIndex(lyrics, progress) >= 0);
    }

    private void drawBackdrop(PoseStack matrices, WorldRenderBatch layers, ClientVideoScreen screen, int tint) {
        long now = System.nanoTime();
        if (fadeStart != 0 && now - fadeStart >= BACKDROP_FADE_NANOS) {
            fadeStart = 0;
            previousBackground = null;
            keepVisibleCovers();
        }
        URI next = covers.background(cover) != null ? cover : covers.background(coverFallback) != null ? coverFallback : null;
        boolean pending = details != null || covers.loading(cover) || covers.loading(coverFallback);
        if (fadeStart == 0 && (next != null || !pending) && !java.util.Objects.equals(next, currentBackground)) {
            previousBackground = currentBackground;
            currentBackground = next;
            fadeStart = now;
            keepVisibleCovers();
        }
        Identifier current = backdrop(currentBackground);
        if (fadeStart == 0) {
            VideoPlayerRenderer.drawMusicTexture(current, matrices, layers, screen, tint);
            return;
        }
        float fraction = Math.clamp((now - fadeStart) / (float) BACKDROP_FADE_NANOS, 0, 1);
        int alpha = Math.min(254, Math.round(255 * fraction * fraction * (3 - 2 * fraction)));
        VideoPlayerRenderer.drawMusicTexture(backdrop(previousBackground), matrices, layers, screen, tint);
        VideoPlayerRenderer.drawMusicTexture(current, matrices, layers, screen, (tint & 0xFFFFFF) | alpha << 24);
    }

    private Identifier backdrop(URI address) {
        Identifier background = covers.background(address);
        return background == null ? BACKDROP : background;
    }

    private void keepVisibleCovers() {
        var retained = new java.util.LinkedHashSet<URI>();
        for (URI address : new URI[]{cover, coverFallback, currentBackground, previousBackground}) {
            if (address != null) retained.add(address);
        }
        covers.showImages(List.copyOf(retained));
    }

    private float[] wave(long progress) {
        if (!instrumental) return NO_WAVE;
        var bars = new float[11];
        for (int i = 0; i < bars.length; i++) {
            double ripple = (1 + Math.sin(progress * .0017 - i * .42)) * .5;
            bars[i] = (float) (1 + 4 * ripple * (1 - Math.abs(i - 5) / 8f));
        }
        return bars;
    }

    private static String time(long milliseconds) {
        long seconds = Math.max(0, milliseconds / 1000);
        long remainder = seconds % 60;
        return seconds / 60 + (remainder < 10 ? ":0" : ":") + remainder;
    }

    private void drawLyrics(List<MusicText> items, long progress) {
        int current = MusicLyrics.currentIndex(lyrics, progress);
        int first = Math.max(0, current - 3);
        int last = Math.min(lyrics.size() - 1, current + 3);
        float[] positions = new float[last - first + 1];
        boolean[] wrapped = new boolean[positions.length];
        float previousHalfHeight = 0;
        for (int i = first; i <= last; i++) {
            int offset = i - first;
            wrapped[offset] = lyricWraps(lyrics.get(i).text());
            float halfHeight = wrapped[offset] ? WRAPPED_LINE_HEIGHT * .5f : 0;
            if (offset > 0) {
                positions[offset] = positions[offset - 1] + SPACING + previousHalfHeight + halfHeight;
            }
            previousHalfHeight = halfHeight;
        }
        float anchor = current < 0 ? -SPACING : positions[current - first];
        float scroll = 0;
        if (current > 0) {
            long start = lyrics.get(current).timeMs();
            long duration = current + 1 < lyrics.size() ? lyrics.get(current + 1).timeMs() - start : 580;
            float fraction = Math.clamp((progress - start) / (float) Math.clamp(duration, 1, 580), 0f, 1f);
            float remaining = 1 - fraction;
            float distance = anchor - positions[current - first - 1];
            scroll = remaining * remaining * remaining * distance;
        }
        for (int i = first; i <= last; i++) {
            float y = CENTER + positions[i - first] - anchor + scroll;
            float distance = Math.abs(y - CENTER);
            float halfHeight = wrapped[i - first] ? WRAPPED_LINE_HEIGHT * .5f : 0;
            if (distance + halfHeight > 37) continue;
            float focus = current >= 0 ? Math.max(0, 1 - distance / SPACING) : 0;
            float proximity = Math.clamp((2 * SPACING - distance + halfHeight) / SPACING, 0, 1);
            int muted = CoverPalette.mix(DISTANT, MUTED, proximity);
            int color = CoverPalette.mix(muted, 0xFFFFF1E7, focus);
            float regularScale = .49f + (NEARBY_LYRIC_SCALE - .49f) * proximity;
            float scale = regularScale + (ACTIVE_LYRIC_SCALE - regularScale) * focus;
            String lyric = lyrics.get(i).text();
            boolean emphasized = focus >= .6f;
            if (wrapped[i - first]) {
                addPrepared(items, new TextKey(lyric, 272, emphasized, 2), LYRICS_X, y, .56f, color, color);
            } else {
                var key = new TextKey(lyric, 260, emphasized, 1);
                var lines = prepared(key);
                if (!lines.isEmpty()) scale = Math.min(scale, LYRIC_WIDTH / (float) Math.max(1, lines.getFirst().width()));
                addPrepared(items, key, LYRICS_X, y, scale, color, color);
            }
        }
    }

    private boolean lyricWraps(String lyric) {
        return prepared(new TextKey(lyric, 260, true, 2)).size() > 1;
    }

    private void addRight(List<MusicText> items, String text, float right, float y, int width, float scale, int color) {
        if (text.isBlank()) return;
        var lines = prepared(new TextKey(text, (int) (width / scale), false, 1));
        if (lines.isEmpty()) return;
        var line = lines.getFirst();
        float displayed = Math.max(1, line.width() * scale);
        items.add(new MusicText(line.text(), right - displayed, y, scale, color, color, displayed, false));
    }

    private List<PreparedLine> prepared(TextKey key) {
        var result = textLayouts.computeIfAbsent(key, this::prepare);
        if (textLayouts.size() > LYRICS_CACHE_LIMIT) textLayouts.pollFirstEntry();
        return result;
    }

    private void add(List<MusicText> items, String value, float x, float y, int width, float scale,
                     int color, int endColor, boolean emphasized, int maxLines) {
        if (value == null || value.isBlank()) return;
        var key = new TextKey(value, Math.max(1, (int) (width / scale)), emphasized, maxLines);
        addPrepared(items, key, x, y, scale, color, endColor);
    }

    private void addPrepared(List<MusicText> items, TextKey key, float x, float y, float scale, int color, int endColor) {
        if (key.text().isBlank()) return;
        var lines = prepared(key);
        float lineHeight = 20 * scale;
        float firstY = y - (lines.size() - 1) * lineHeight * 0.5f;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            items.add(new MusicText(line.text(), x, firstY + i * lineHeight, scale, color, endColor,
                    Math.max(1, line.width() * scale), key.emphasized()));
        }
    }

    private List<PreparedLine> prepare(TextKey key) {
        var font = Minecraft.getInstance().font;
        var style = Style.EMPTY.withFont(key.emphasized() ? SEMIBOLD : REGULAR);
        var content = Component.literal(key.text()).withStyle(style);
        int width = key.width();
        var wrapped = font.splitIgnoringLanguage(content, width);
        var prepared = new ArrayList<PreparedLine>(key.maxLines());
        for (int i = 0; i < Math.min(key.maxLines(), wrapped.size()); i++) {
            var row = wrapped.get(i);
            var line = Component.literal(row.getString()).withStyle(style);
            if (i == key.maxLines() - 1 && wrapped.size() > key.maxLines()) {
                var ellipsis = Component.literal("…").withStyle(style);
                var fitted = font.substrByWidth(row, Math.max(0, width - font.width(ellipsis)));
                line = Component.literal(fitted.getString()).withStyle(style).append(ellipsis);
            }
            prepared.add(new PreparedLine(font.prepareText(line.getVisualOrderText(), 0, 0, WHITE, false, true, 0),
                    font.width(line)));
        }
        return List.copyOf(prepared);
    }

    void close() {
        resetTrack();
        covers.close();
        previousBackground = null;
        currentBackground = null;
        fadeStart = 0;
    }

    private void resetTrack() {
        var oldDetails = details;
        var oldLyrics = lyricRequest;
        details = null;
        lyricRequest = null;
        if (oldDetails != null) oldDetails.cancel();
        if (oldLyrics != null) oldLyrics.cancel(true);
        cover = null;
        coverFallback = null;
        title = "";
        artist = "";
        lyrics = List.of();
        instrumental = false;
        textLayouts.clear();
    }

    private static FontDescription.Resource font(String path) {
        return new FontDescription.Resource(Identifier.fromNamespaceAndPath("cloudvideo", path));
    }

    private record TextKey(String text, int width, boolean emphasized, int maxLines) {}
    private record PreparedLine(Font.PreparedText text, int width) {}
}
