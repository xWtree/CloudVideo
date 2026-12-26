package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.VideoPlayerClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.github.squi2rel.vp.creation.CloudVideoCovers;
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
    private static final Identifier BACKDROP = Identifier.fromNamespaceAndPath("cloudvideo", "textures/world/music-palette.png");
    private static final FontDescription.Resource REGULAR = font("ui");
    private static final FontDescription.Resource SEMIBOLD = font("ui_semibold");
    private static final float SPACING = 22.272f;
    private static final float WRAPPED_LINE_HEIGHT = 10.6f;
    private static final int LYRICS_CACHE_LIMIT = 64;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0x94FFFFFF;
    private static final long BACKDROP_FADE_NANOS = 1_800_000_000L;
    private final long animationStart = System.nanoTime();
    private long lastFrame;
    private long animationTime;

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
    private String album = "";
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
            if (!song.title().isBlank()) title = song.title();
            artist = song.author();
            album = song.album();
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

    void draw(PoseStack matrices, WorldRenderBatch consumers, ClientVideoScreen target, long progress, long duration) {
        var layout = MusicLayout.of(target);
        long now = System.nanoTime();
        boolean paused = target.getScreen().player.isPaused();
        if (!paused && lastFrame != 0) animationTime += now - lastFrame;
        lastFrame = now;
        float rotation = (float) ((animationTime % 30_000_000_000L) * (Math.PI / 15_000_000_000D));
        int brightness = Math.clamp(Math.round(VideoPlayerClient.config.brightness * 2.55f), 0, 255);
        float fade = updateCover(now);
        // 色带周期为 100 圈，各分量在周期边界连续。只在切歌期间多绘一层。
        int phase = (int) ((now - animationStart) * 2.2e-10 * (65536 / (200 * Math.PI))) & 65535;
        int tint = phase << 8 | brightness;
        if (fade < 1) VideoPlayerRenderer.drawMusicTexture(backdrop(previousBackground), matrices, consumers,
                target, layout, 0xFF000000 | tint);
        if (fade > 0) VideoPlayerRenderer.drawMusicTexture(backdrop(currentBackground), matrices, consumers,
                target, layout, (fade < 1 ? Math.min(254, Math.round(255 * fade)) : 255) << 24 | tint);
        List<MusicText> items = new ArrayList<>(14);
        addInfo(items, layout);
        if (instrumental) {
            add(items, Component.translatable("cloudvideo.world_instrumental").getString(), layout.textX(),
                    layout.lyricsY() - 6, layout.textWidth(), .54f, WHITE, true, 1);
            add(items, Component.translatable("cloudvideo.world_instrumental_detail").getString(), layout.textX(),
                    layout.lyricsY() + 8, layout.textWidth(), .37f, MUTED, false, 1);
        } else if (lyrics.isEmpty()) {
            String key = lyricRequest == null ? "cloudvideo.world_lyrics_missing" : "cloudvideo.world_lyrics_loading";
            add(items, Component.translatable(key).getString(), layout.textX(), layout.lyricsY(),
                    layout.textWidth(), .45f, MUTED, false, 1);
        } else {
            drawLyrics(items, layout, progress);
        }
        addTime(items, time(progress), layout.inset(), layout.progressY(), false);
        addTime(items, duration > 0 ? time(duration) : "--:--", layout.textureWidth() - layout.inset(), layout.progressY(), true);
        float fraction = duration > 0 ? Math.clamp(progress / (float) duration, 0, 1) : 0;
        ClientDanmakuRenderer.drawMusicOverlay(consumers, target, layout, covers.texture(previousBackground),
                covers.texture(currentBackground), fade, items, fraction, rotation, paused, brightness);
    }

    private float updateCover(long now) {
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
        return fadeStart == 0 ? 1 : smooth((now - fadeStart) / (float) BACKDROP_FADE_NANOS);
    }

    private static float smooth(float t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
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

    private void addInfo(List<MusicText> items, MusicLayout layout) {
        float x = layout.textX(), y = layout.centerY() - 83.4f;
        float width = layout.textWidth();
        float titleScale = .80f;
        var heading = new TextKey(title, (int) (width / titleScale), true, 2);
        boolean wrap = prepared(heading).size() > 1;
        if (wrap) titleScale = .61f;
        add(items, title, x, y, width, titleScale, WHITE, true, 2);
        float subY = y + (wrap ? 19.6f : 14.95f);
        float subScale = .34f;
        float artistWidth = artist.isBlank() ? 0 : album.isBlank() ? width : width * .56f;
        if (artistWidth > 0) {
            int before = items.size();
            add(items, artist, x, subY, artistWidth, subScale, 0xBBFFFFFF, false, 1);
            if (!album.isBlank() && items.size() > before) {
                float used = items.getLast().width() + 3.4f;
                add(items, "·", x + used, subY, 4f, subScale, 0x81FFFFFF, true, 1);
                x += used + 5.1f;
                width -= used + 5.1f;
            }
        }
        add(items, album, x, subY, width, subScale, 0x96FFFFFF, false, 1);
    }

    private static String time(long milliseconds) {
        long seconds = Math.max(0, milliseconds / 1000);
        long minutes = seconds / 60;
        return (minutes < 10 ? "0" : "") + minutes + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
    }

    private void drawLyrics(List<MusicText> items, MusicLayout layout, long progress) {
        int current = MusicLyrics.currentIndex(lyrics, progress);
        int first = Math.max(0, current - 3);
        int last = Math.min(lyrics.size() - 1, current + 3);
        float[] positions = new float[last - first + 1];
        float[] extra = new float[positions.length];
        int lineWidth = (int) (layout.textWidth() / .45f);
        for (int i = first; i <= last; i++) {
            int j = i - first;
            if (prepared(new TextKey(lyrics.get(i).text(), lineWidth, true, 2)).size() > 1)
                extra[j] = WRAPPED_LINE_HEIGHT * .5f;
            if (j > 0) positions[j] = positions[j - 1] + SPACING + extra[j - 1] + extra[j];
        }
        float anchor = current < 0 ? -SPACING : positions[current - first];
        float scroll = 0;
        if (current > 0) {
            long start = lyrics.get(current).timeMs();
            long duration = current + 1 < lyrics.size() ? lyrics.get(current + 1).timeMs() - start : 840;
            float remain = 1 - smooth((progress - start) / (float) Math.clamp(duration, 1, 840));
            scroll = remain * (anchor - positions[current - first - 1]);
        }
        for (int i = first; i <= last; i++) {
            float offset = positions[i - first] - anchor + scroll;
            float dist = Math.abs(offset);
            if (dist > 57) continue;
            float step = dist / SPACING;
            float hot = current < 0 ? 0 : smooth(1 - step);
            float opacity = .99f - .41f * Math.min(1, step) - .17f * Math.max(0, step - 1);
            opacity *= Math.clamp((58.88f - dist - extra[i - first]) / 22.37f, 0, 1);
            int color = Math.round(255 * opacity) << 24 | 0xFFFFFF;
            String text = lyrics.get(i).text();
            boolean bold = hot > .50f;
            float scale = .45f * (1 + .19f * hot);
            var key = new TextKey(text, lineWidth, bold, 2);
            for (var row : prepared(key)) scale = Math.min(scale, layout.textWidth() / Math.max(1, row.width()));
            addPrepared(items, key, layout.textX(), layout.lyricsY() + offset, scale, color);
        }
    }

    private void addTime(List<MusicText> items, String stamp, float x, float y, boolean right) {
        var line = prepared(new TextKey(stamp, 180, true, 1)).getFirst();
        float scale = Math.min(.269f, 14f / Math.max(1, line.width()));
        float width = line.width() * scale;
        items.add(new MusicText(line.text(), right ? x - width : x, y, scale, 0xCCFFFFFF, width));
    }

    private List<PreparedLine> prepared(TextKey key) {
        var result = textLayouts.computeIfAbsent(key, this::prepare);
        if (textLayouts.size() > LYRICS_CACHE_LIMIT) textLayouts.pollFirstEntry();
        return result;
    }

    private void add(List<MusicText> items, String value, float x, float y, float width, float scale,
                     int color, boolean emphasized, int maxLines) {
        if (value == null || value.isBlank()) return;
        var key = new TextKey(value, Math.max(1, (int) (width / scale)), emphasized, maxLines);
        addPrepared(items, key, x, y, scale, color);
    }

    private void addPrepared(List<MusicText> items, TextKey key, float x, float y, float scale, int color) {
        var lines = prepared(key);
        float lineHeight = 20 * scale;
        float firstY = y - (lines.size() - 1) * lineHeight * .5f;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            items.add(new MusicText(line.text(), x, firstY + i * lineHeight, scale, color, Math.max(1, line.width() * scale)));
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
        album = "";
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
