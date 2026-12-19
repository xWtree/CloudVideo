package com.github.squi2rel.vp.mixin.client;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderPipelines.class)
public interface PipelineAccess {
    @Invoker("register")
    static RenderPipeline cloudvideo$register(RenderPipeline pipeline) { throw new AssertionError(); }
    @Accessor("GUI_TEXTURED_SNIPPET")
    static RenderPipeline.Snippet cloudvideo$gui() { throw new AssertionError(); }
    @Accessor("DEBUG_FILLED_SNIPPET") static RenderPipeline.Snippet cloudvideo$debug() { throw new AssertionError(); }
}
