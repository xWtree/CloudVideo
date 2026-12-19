package com.github.squi2rel.vp.mixin.client;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipelines.class)
public interface GuiTextPipelineAccessor {
    @Accessor("GUI_TEXT_SNIPPET")
    static RenderPipeline.Snippet cloudvideo$getGuiTextSnippet() {
        throw new AssertionError();
    }

    @Accessor("WORLD_TEXT_SNIPPET")
    static RenderPipeline.Snippet cloudvideo$getWorldTextSnippet() {
        throw new AssertionError();
    }
}
