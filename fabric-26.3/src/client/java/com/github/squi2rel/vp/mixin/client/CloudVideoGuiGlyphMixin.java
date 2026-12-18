package com.github.squi2rel.vp.mixin.client;

import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlyphRenderState.class)
abstract class CloudVideoGuiGlyphMixin {
    @Shadow @Final private TextRenderable renderable;

    @Unique private static RenderPipeline cloudvideo$textPipeline;

    @Inject(method = "pipeline", at = @At("RETURN"), cancellable = true)
    private void cloudvideo$useCoverageShader(CallbackInfoReturnable<RenderPipeline> result) {
        if (result.getReturnValue() != RenderPipelines.GUI_TEXT_GRAYSCALE || !cloudvideo$ownsGlyph()) return;
        if (cloudvideo$textPipeline == null) {
            cloudvideo$textPipeline = RenderPipelines.register(RenderPipeline.builder(GuiTextPipelineAccessor.cloudvideo$getGuiTextSnippet())
                    .withLocation(Identifier.fromNamespaceAndPath("cloudvideo", "pipeline/glyph"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("cloudvideo", "core/glyph")).build());
        }
        result.setReturnValue(cloudvideo$textPipeline);
    }

    @ModifyArg(method = "textureSetup", at = @At(value = "INVOKE", target =
            "Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"))
    private FilterMode cloudvideo$filterGuiGlyph(FilterMode filter) {
        return cloudvideo$ownsGlyph() ? FilterMode.LINEAR : filter;
    }

    @Unique
    private boolean cloudvideo$ownsGlyph() {
        return renderable.textureView().texture().getLabel().startsWith("cloudvideo:");
    }
}
