package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

final class CloudVideoCovers {
    private static final AtomicInteger IDS = new AtomicInteger();
    private final Map<URI, Cover> visible = new HashMap<>();
    private URI featured;

    Identifier texture(BiliCatalogClient.Video video, boolean large) {
        Cover cover = visible.get(large ? featured : video.cover());
        if (large && (cover == null || !cover.loaded)) cover = visible.get(video.cover());
        return cover != null && cover.loaded ? cover.id : null;
    }

    Identifier texture(URI uri) {
        Cover cover = visible.get(uri);
        return cover != null && cover.loaded ? cover.id : null;
    }

    void show(List<BiliCatalogClient.Video> videos, BiliCatalogClient.Video selected, int featuredPixels) {
        var addresses = new LinkedHashSet<URI>();
        for (var video : videos) if (video.cover() != null) addresses.add(video.cover());
        featured = selected == null ? null : featuredAddress(selected.cover(), featuredPixels);
        if (featured != null) addresses.add(featured);
        update(addresses);
    }

    void showImages(List<URI> addresses) {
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
        call.result().thenApplyAsync(CloudVideoCovers::decode).whenComplete((image, error) ->
                Minecraft.getInstance().execute(() -> {
                    if (image == null) return;
                    if (visible.get(address) != cover) {
                        image.close();
                        return;
                    }
                    DynamicTexture texture;
                    try {
                        texture = new CoverTexture(image);
                    } catch (RuntimeException ex) {
                        image.close();
                        return;
                    }
                    try {
                        Minecraft.getInstance().getTextureManager().register(cover.id, texture);
                        cover.loaded = true;
                    } catch (RuntimeException failed) {
                        texture.close();
                    }
                }));
    }

    private static NativeImage decode(byte[] data) {
        // 封面接口应返回 PNG。先限制像素尺寸，避免异常封面占用大量内存。
        if (data.length < 24 || data[0] != (byte) 137 || data[1] != 80 || data[2] != 78 || data[3] != 71) return null;
        var header = java.nio.ByteBuffer.wrap(data);
        int width = header.getInt(16);
        int height = header.getInt(20);
        if (width < 1 || height < 1 || width > 1280 || height > 720) return null;
        try {
            return NativeImage.read(data);
        } catch (IOException invalid) {
            return null;
        }
    }

    void close() {
        visible.values().forEach(Cover::close);
        visible.clear();
        featured = null;
    }

    private static final class Cover {
        final Identifier id = CloudVideoSkin.id("covers/" + IDS.incrementAndGet());
        final BiliCatalogClient.Call<byte[]> request;
        boolean loaded;

        Cover(URI address) {
            request = BiliCatalogClient.cover(address);
        }

        void close() {
            request.cancel();
            if (loaded) Minecraft.getInstance().getTextureManager().release(id);
        }
    }

    private static final class CoverTexture extends DynamicTexture {
        CoverTexture(NativeImage pixels) {
            super(() -> "CloudVideo cover", pixels);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }
}
