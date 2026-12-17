package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.mixin.client.GlDeviceAccessor;
import com.github.squi2rel.vp.mixin.client.GpuDeviceAccessor;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.renderpearl.backend.opengl.GlTextureView;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;

public final class ExternalGlTexture extends AbstractTexture {
    public ExternalGlTexture(int glId, int width, int height) {
        WrappedTexture texture = new WrappedTexture(glId, width, height);
        this.texture = texture;
        this.textureView = new WrappedTextureView(texture);
        this.sampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.CLAMP_TO_EDGE,
                AddressMode.CLAMP_TO_EDGE,
                FilterMode.LINEAR,
                FilterMode.LINEAR,
                false
        );
    }

    @Override
    public void close() {
        // 先释放视图的引用和 FBO 缓存，外部 GL 纹理仍由播放后端所有。
        if (textureView != null) textureView.close();
        if (texture instanceof WrappedTexture wrapped) {
            wrapped.markClosed();
        }
        texture = null;
        textureView = null;
    }

    private static final class WrappedTexture extends GlTexture {
        private WrappedTexture(int glId, int width, int height) {
            super(
                    GpuTexture.USAGE_TEXTURE_BINDING,
                    "VideoPlayer external texture " + glId,
                    GpuFormat.RGBA8_UNORM,
                    Math.max(1, width),
                    Math.max(1, height),
                    1,
                    1,
                    glId,
                    ((GlDeviceAccessor) ((GpuDeviceAccessor) (Object) RenderSystem.getDevice()).videoplayer$getBackend())
                            .videoplayer$getFrameBufferCache()
            );
        }

        @Override
        public void close() {
            markClosed();
        }

        private void markClosed() {
            this.closed = true;
        }
    }

    private static final class WrappedTextureView extends GlTextureView {
        private WrappedTextureView(WrappedTexture texture) {
            super(
                    texture,
                    0,
                    1,
                    ((GlDeviceAccessor) ((GpuDeviceAccessor) (Object) RenderSystem.getDevice()).videoplayer$getBackend())
                            .videoplayer$getFrameBufferCache()
            );
        }
    }
}
