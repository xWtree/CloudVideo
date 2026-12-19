package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.ScreenRenderer;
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
    static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath("cloudvideo", "textures/world/record-lyrics.png");
    private static final FontDescription.Resource REGULAR = font("ui");
    private static final FontDescription.Resource SEMIBOLD = font("ui_semibold");
    private static final FontDescription.Resource IRIS_REGULAR = font("music_iris_regular");
    private static final FontDescription.Resource IRIS_SEMIBOLD = font("music_iris_semibold");
    private static final int LYRICS_X = 178;
    private static final float CENTER = 120;
    private static final float SPACING = 20.35f;
    private static final float LYRIC_SCALE = .8f;
    private static final float ACTIVE_LYRIC_SCALE = .96f;
    private static final float NEARBY_LYRIC_SCALE = .69f;
    private static final int LYRIC_WRAP_WIDTH = 193;
    private static final int WHITE = 0xFFEFF4FF;
    private static final int MUTED = 0xFF747B8C;
    private static final float[] NO_WAVE = {};
    private static final int MAX_LAYOUTS = 24;

    private final CloudVideoCovers covers = new CloudVideoCovers(640);
    private final LinkedHashMap<TextKey, List<PreparedLine>> textLayouts = new LinkedHashMap<>(MAX_LAYOUTS, 0.75f, true);
    private boolean useRgbaGlyphs;
    private Call<Page> details;
    private CompletableFuture<List<MusicLyrics.Line>> lyricRequest;
    private List<MusicLyrics.Line> lyrics = List.of();
    private URI cover;
    private URI coverFallback;
    private String title = "";
    private String artist = "";
    private boolean instrumental;
    private CoverPalette visiblePalette = CoverPalette.DEFAULT;
    private CoverPalette paletteFrom = CoverPalette.DEFAULT;
    private CoverPalette paletteTo = CoverPalette.DEFAULT;
    private long paletteChangedAt;

    void open(VideoInfo info) {
        close();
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
            covers.showImages(cover.equals(coverFallback) ? List.of(cover) : List.of(cover, coverFallback));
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

    void draw(WorldRenderBatch consumers, ClientVideoScreen target, long progress, long duration) {
        boolean rgbaGlyphs = !ScreenRenderer.useMusicShaders();
        if (useRgbaGlyphs != rgbaGlyphs) {
            useRgbaGlyphs = rgbaGlyphs;
            textLayouts.clear();
        }
        Identifier art = covers.texture(cover);
        var palette = palette(art != null ? cover : coverFallback);
        if (art == null) art = covers.texture(coverFallback);
        List<MusicText> items = new ArrayList<>(12);
        add(items, title, 171, 31, 186, .99f, palette.start(), palette.end(), true, 1);
        add(items, artist, 171, 51, 186, .53f, MUTED, MUTED, false, 1);
        if (instrumental) {
            String label = Component.translatableWithFallback("cloudvideo.world_instrumental", "Instrumental").getString();
            add(items, label, LYRICS_X, 125, 178, .83f, palette.start(), palette.end(), true, 1);
            String description = Component.translatableWithFallback("cloudvideo.world_instrumental_detail", "Instrumental · No lyrics").getString();
            add(items, description, LYRICS_X, 144, 178, .54f, MUTED, MUTED, false, 1);
        } else if (lyrics.isEmpty()) {
            String status = lyricRequest == null
                    ? Component.translatableWithFallback("cloudvideo.world_lyrics_missing", "Lyrics unavailable").getString()
                    : Component.translatableWithFallback("cloudvideo.world_lyrics_loading", "Loading lyrics…").getString();
            add(items, status, LYRICS_X, CENTER, 184, LYRIC_SCALE, MUTED, MUTED, false, 1);
        } else {
            drawLyrics(items, progress, palette);
        }
        add(items, time(progress), 20, 199.5f, 20, .55f, MUTED, MUTED, false, 1);
        add(items, duration > 0 ? time(duration) : "–:–", 348, 199.5f, 23, .55f, MUTED, MUTED, false, 1);
        float fraction = duration > 0 ? Math.clamp(progress / (float) duration, 0, 1) : 0;
        ClientDanmakuRenderer.drawMusicOverlay(consumers, target, ScreenTextureRegion.RECORD_WIDTH,
                ScreenTextureRegion.RECORD_HEIGHT, art, items, fraction, wave(progress), palette,
                !instrumental && !lyrics.isEmpty());
    }

    private CoverPalette palette(URI artwork) {
        var next = covers.palette(artwork);
        long now = System.nanoTime();
        if (!paletteTo.equals(next)) {
            paletteFrom = visiblePalette;
            paletteTo = next;
            paletteChangedAt = now;
        }
        if (visiblePalette.equals(paletteTo)) return visiblePalette;
        float fraction = Math.clamp((now - paletteChangedAt) / 280_000_000f, 0f, 1f);
        if (fraction >= 1) return visiblePalette = paletteTo;
        float eased = fraction * fraction * (3 - 2 * fraction);
        visiblePalette = new CoverPalette(CoverPalette.mix(paletteFrom.start(), paletteTo.start(), eased),
                CoverPalette.mix(paletteFrom.end(), paletteTo.end(), eased));
        return visiblePalette;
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

    private void drawLyrics(List<MusicText> items, long progress, CoverPalette palette) {
        int current = MusicLyrics.currentIndex(lyrics, progress);
        float scroll = 0;
        if (current > 0) {
            long start = lyrics.get(current).timeMs();
            long duration = current + 1 < lyrics.size() ? lyrics.get(current + 1).timeMs() - start : 580;
            float fraction = Math.clamp((progress - start) / (float)Math.clamp(duration, 1, 580), 0f, 1f);
            float remaining = 1 - fraction;
            scroll = remaining * remaining * remaining * SPACING;
        }
        for (int i = Math.max(0, current - 3); i <= Math.min(lyrics.size() - 1, current + 3); i++) {
            float delta = i - current + scroll / SPACING;
            float y = CENTER + delta * SPACING;
            float visibility = Math.clamp((53 - Math.abs(y - CENTER)) / 23, 0, 1);
            if (visibility <= 0) continue;
            float focus = current >= 0 ? Math.max(0, 1 - Math.abs(delta)) : 0;
            int muted = CoverPalette.mix(MUTED, 0xFFFFFFFF, .48f - visibility * .34f);
            float scale = NEARBY_LYRIC_SCALE + (ACTIVE_LYRIC_SCALE - NEARBY_LYRIC_SCALE) * focus;
            addPrepared(items, new TextKey(lyrics.get(i).text(), LYRIC_WRAP_WIDTH, focus >= .6f, 2), LYRICS_X, y, scale,
                    CoverPalette.mix(muted, palette.start(), focus), CoverPalette.mix(muted, palette.end(), focus));
        }
    }

    private void add(List<MusicText> items, String value, float x, float y, int width, float scale,
                     int color, int endColor, boolean emphasized, int maxLines) {
        if (value == null || value.isBlank()) return;
        var key = new TextKey(value, Math.max(1, (int) (width / scale)), emphasized, maxLines);
        addPrepared(items, key, x, y, scale, color, endColor);
    }

    private void addPrepared(List<MusicText> items, TextKey key, float x, float y, float scale, int color, int endColor) {
        if (key.text().isBlank()) return;
        var lines = textLayouts.computeIfAbsent(key, this::prepare);
        if (textLayouts.size() > MAX_LAYOUTS) textLayouts.pollFirstEntry();
        // 双行歌词收在同一行距内，避免换行时遮住相邻歌词。
        if (lines.size() > 1) scale = Math.min(scale, .58f);
        float lineHeight = 14 * scale;
        float firstY = y - (lines.size() - 1) * lineHeight * 0.5f;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            items.add(new MusicText(line.text(), x, firstY + i * lineHeight, scale, color, endColor,
                    Math.max(1, line.width() * scale), key.emphasized()));
        }
    }

    private List<PreparedLine> prepare(TextKey key) {
        var font = Minecraft.getInstance().font;
        var regular = useRgbaGlyphs ? IRIS_REGULAR : REGULAR;
        var semibold = useRgbaGlyphs ? IRIS_SEMIBOLD : SEMIBOLD;
        var style = Style.EMPTY.withFont(key.emphasized() ? semibold : regular);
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
        var oldDetails = details;
        var oldLyrics = lyricRequest;
        details = null;
        lyricRequest = null;
        if (oldDetails != null) oldDetails.cancel();
        if (oldLyrics != null) oldLyrics.cancel(true);
        covers.close();
        cover = null;
        coverFallback = null;
        title = "";
        artist = "";
        lyrics = List.of();
        instrumental = false;
        visiblePalette = CoverPalette.DEFAULT;
        paletteFrom = CoverPalette.DEFAULT;
        paletteTo = CoverPalette.DEFAULT;
        textLayouts.clear();
    }

    private static FontDescription.Resource font(String path) {
        return new FontDescription.Resource(Identifier.fromNamespaceAndPath("cloudvideo", path));
    }

    private record TextKey(String text, int width, boolean emphasized, int maxLines) {}
    private record PreparedLine(Font.PreparedText text, int width) {}
}
