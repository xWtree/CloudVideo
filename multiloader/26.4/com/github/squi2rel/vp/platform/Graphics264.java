package com.github.squi2rel.vp.platform;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import com.github.squi2rel.vp.mixin.client.ScreenAccess;

public final class Graphics264 {
    private Graphics264() {}
    public interface Draw {
        void render(GuiGraphicsExtractor graphics, int x, int y, float delta);
    }

    public static void add(Screen screen, Draw callback) {
        ((ScreenAccess)screen).cloudvideo$renderables().add(g ->
                callback.render(g, g.mouseX(), g.mouseY(), g.partialTicks()));
    }

    // 对应 26.4 系列的世界文字管线，调用处再指定音乐屏幕片段着色器。
    public static RenderPipeline.Builder worldText() {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                .withVertexShader("core/text")
                .withFragmentShader("core/text")
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                .withShaderDefine("AFFECTED_BY_FOG_AND_LIGHT");
    }

    public static RenderPipeline.Builder textured() {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withVertexShader("core/position_tex_color")
                .withFragmentShader("core/position_tex_color")
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
    }
}
