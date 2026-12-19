package com.github.squi2rel.vp.platform;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.*;
import java.util.function.Supplier;

public class DynamicTexture extends ExternalTextureProvider implements AutoCloseable {
    private TextureResources image;
    public DynamicTexture(Supplier<String> label, NativeImage pixels) {
        this(upload(label, pixels));
    }
    private static TextureResources upload(Supplier<String> label, NativeImage pixels) {
        try (pixels) {
            return TextureResources.from2dImage(label, pixels);
        }
    }
    protected DynamicTexture(TextureResources resources) {
        super(resources);
        image = resources;
    }
    @Override public void releaseTexture(TextureHandle handle) { close(); }
    @Override public void close() {
        if (image != null) image.close();
        image = null;
    }
}
