package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient;
import com.github.squi2rel.vp.provider.music.CloudMusicCatalog;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.net.URI;
import java.util.HashMap;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class CloudVideoCovers {
    private static final AtomicInteger IDS = new AtomicInteger();
    private final Map<URI, Cover> visible = new HashMap<>();
    private final int musicImageSize;
    private final boolean musicBackgrounds;
    private URI featured;

    public CloudVideoCovers() {
        this(256);
    }

    public CloudVideoCovers(int musicImageSize) {
        this(musicImageSize, false);
    }

    public CloudVideoCovers(int musicImageSize, boolean musicBackgrounds) {
        this.musicImageSize = musicImageSize;
        this.musicBackgrounds = musicBackgrounds;
    }

    Identifier texture(BiliCatalogClient.Video video, boolean large) {
        Cover cover = visible.get(large ? featured : video.cover());
        if (large && (cover == null || !cover.loaded)) cover = visible.get(video.cover());
        return cover != null && cover.loaded ? cover.id : null;
    }

    public Identifier texture(URI uri) {
        Cover cover = visible.get(uri);
        return cover != null && cover.loaded ? cover.id : null;
    }

    public Identifier background(URI uri) {
        Cover cover = visible.get(uri);
        return cover != null && cover.backgroundLoaded ? cover.background : null;
    }

    public boolean loading(URI uri) {
        Cover cover = visible.get(uri);
        return cover != null && !cover.finished;
    }

    public CoverPalette palette(URI uri) {
        Cover cover = visible.get(uri);
        return cover == null || cover.palette == null ? CoverPalette.DEFAULT : cover.palette;
    }

    void show(List<BiliCatalogClient.Video> videos, BiliCatalogClient.Video selected, int featuredPixels) {
        var addresses = new LinkedHashSet<URI>();
        for (var video : videos) if (video.cover() != null) addresses.add(video.cover());
        featured = selected == null ? null : featuredAddress(selected.cover(), featuredPixels);
        if (featured != null) addresses.add(featured);
        update(addresses);
    }

    public void showImages(List<URI> addresses) {
        featured = null;
        update(addresses);
    }

    private void update(Collection<URI> addresses) {
        visible.entrySet().removeIf(entry -> {
            if (addresses.contains(entry.getKey())) return false;
            entry.getValue().close();
            return true;
        });
        for (URI address : addresses) {
            if (visible.containsKey(address)) continue;
            var cover = new Cover(address);
            visible.put(address, cover);
            load(address, cover);
        }
    }

    private static URI featuredAddress(URI thumbnail, int pixels) {
        if (thumbnail == null || pixels <= 360) return thumbnail;
        String size = pixels <= 640 ? "@640w_360h_" : pixels <= 864 ? "@864w_486h_" : "@1280w_720h_";
        return URI.create(thumbnail.toString().replace("@360w_202h_", size));
    }

    private void load(URI address, Cover cover) {
        var call = cover.request;
        call.result().thenApplyAsync(data -> {
            boolean music = CloudMusicCatalog.isMusicCover(address);
            NativeImage image = decode(data, music, musicImageSize);
            if (image == null) return null;
            try {
                if (!musicBackgrounds) return new Artwork(image, music ? CoverPalette.extract(image) : null, null);
                NativeImage square = MusicBackdrop.squareArt(image);
                if (square != image) image.close();
                image = square;
                return new Artwork(image, null, MusicBackdrop.fromCover(image));
            } catch (RuntimeException failure) {
                image.close();
                throw failure;
            }
        }).whenComplete((artwork, error) -> Minecraft.getInstance().execute(() -> {
            cover.finished = true;
            if (artwork == null) return;
            if (visible.get(address) != cover) {
                artwork.image().close();
                if (artwork.background() != null) artwork.background().close();
                return;
            }
            cover.loaded = register(cover.id, artwork.image());
            cover.palette = artwork.palette();
            if (artwork.background() != null) {
                cover.backgroundLoaded = register(cover.background, artwork.background());
            }
        }));
    }

    private static boolean register(Identifier id, NativeImage image) {
        DynamicTexture texture = null;
        try {
            texture = new CoverTexture(image);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            return true;
        } catch (RuntimeException failed) {
            if (texture == null) image.close();
            else texture.close();
            return false;
        }
    }

    private record Artwork(NativeImage image, CoverPalette palette, NativeImage background) {}

    private static NativeImage decode(byte[] data, boolean allowJpeg, int musicImageSize) {
        if (allowJpeg && data.length >= 2 && data[0] == (byte) 0xff && data[1] == (byte) 0xd8) return decodeJpeg(data, musicImageSize);
        // 封面接口应返回 PNG。先限制像素尺寸，避免异常封面占用大量内存。
        if (data.length < 24 || data[0] != (byte) 137 || data[1] != 80 || data[2] != 78 || data[3] != 71) return null;
        var header = java.nio.ByteBuffer.wrap(data);
        int width = header.getInt(16);
        int height = header.getInt(20);
        if (width < 1 || height < 1 || width > 1280 || height > (allowJpeg ? 1280 : 720)) return null;
        try {
            return NativeImage.read(data);
        } catch (IOException invalid) {
            return null;
        }
    }

    private static NativeImage decodeJpeg(byte[] data, int maxSize) {
        var readers = ImageIO.getImageReadersByFormatName("JPEG");
        if (!readers.hasNext()) return null;
        var reader = readers.next();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width < 1 || height < 1 || width > 1280 || height > 1280) return null;
            int sample = Math.max(1, (Math.max(width, height) + maxSize - 1) / maxSize);
            var params = reader.getDefaultReadParam();
            params.setSourceSubsampling(sample, sample, 0, 0);
            var decoded = reader.read(0, params);
            var image = new NativeImage(decoded.getWidth(), decoded.getHeight(), false);
            try {
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) image.setPixel(x, y, decoded.getRGB(x, y));
                }
                return image;
            } catch (RuntimeException failure) {
                image.close();
                throw failure;
            }
        } catch (IOException | RuntimeException invalid) {
            return null;
        } finally {
            reader.dispose();
        }
    }

    public void close() {
        visible.values().forEach(Cover::close);
        visible.clear();
        featured = null;
    }

    private static final class Cover {
        final Identifier id = CloudVideoSkin.id("covers/" + IDS.incrementAndGet());
        final BiliCatalogClient.Call<byte[]> request;
        final Identifier background = id.withPath(id.getPath() + "_background");
        boolean loaded;
        boolean backgroundLoaded;
        boolean finished;
        CoverPalette palette;

        Cover(URI address) {
            request = CloudMusicCatalog.isMusicCover(address) ? CloudMusicCatalog.cover(address) : BiliCatalogClient.cover(address);
        }

        void close() {
            request.cancel();
            if (loaded) release(id);
            if (backgroundLoaded) release(background);
        }

        private void release(Identifier texture) {
            com.github.squi2rel.vp.ScreenRenderer.forgetTextureLayer(texture);
            Minecraft.getInstance().getTextureManager().release(texture);
        }
    }

    private static final class CoverTexture extends DynamicTexture {
        CoverTexture(NativeImage pixels) {
            super(() -> "CloudVideo cover", pixels);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }
}
