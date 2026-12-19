package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.mixin.client.GlId;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.*;
import net.minecraft.client.renderer.texture.*;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL43;

// RenderPearl 26.4 隐藏了 GlTexture 构造器。只拥有复制目标，源纹理由解码器释放。
public final class ExternalGlTexture extends ExternalTextureProvider {
    public ExternalGlTexture(int source, int width, int height) {
        super(new VideoHandle(source), (id, path) -> {});
    }

    @Override public void releaseTexture(TextureHandle handle) {
        if (handle instanceof VideoHandle video) video.close();
    }

    private static final class VideoHandle implements TextureHandle {
        private final int source;
        private TextureResources target;
        private int width, height;

        private VideoHandle(int source) { this.source = source; }

        public GpuSampler sampler() {
            return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }

        public GpuTextureView textureView() {
            int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            int w, h;
            try {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
                w = Math.max(1, GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH));
                h = Math.max(1, GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT));
            } finally {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
            }
            if (target == null || w != width || h != height) {
                close();
                var device = RenderSystem.getDevice();
                var texture = device.createTexture("CloudVideo frame", GpuTexture.USAGE_TEXTURE_BINDING
                        | GpuTexture.USAGE_COPY_DST, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
                target = new TextureResources(texture, device.createTextureView(texture), sampler());
                width = w;
                height = h;
            }
            if (target.texture() instanceof GlId gl) {
                GL43.glCopyImageSubData(source, GL11.GL_TEXTURE_2D, 0, 0, 0, 0,
                        gl.cloudvideo$id(), GL11.GL_TEXTURE_2D, 0, 0, 0, 0, width, height, 1);
            }
            return target.textureView();
        }

        private void close() {
            if (target != null) target.close();
            target = null;
        }
    }
}
