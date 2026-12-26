// 26.4 将鼠标与帧进度收进 GuiGraphicsExtractor，纹理注册改由提供器负责。
module.exports=function adapt(file,a){
 // 26.4 的世界渲染方法移除了雾色和一个开关，绘制通道需显式声明颜色与深度附件。
 if(file.endsWith('/GameRendererMixin.java'))a=a.replace('GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V','GpuBufferSlice;Z)V')
 if(file.endsWith('/FrameRenderSnapshot.java'))a=a.replace('target.getColorTextureView(),','net.minecraft.client.renderer.RenderPassLayouts.COLOR_DEPTH, target.getColorTextureView(),')
 const api='com.github.squi2rel.vp.platform.'
 if(file.endsWith('/ScreenRenderer.java')){
  // 26.3 的 Iris 接口绑定旧版 RenderPipeline。检测到 Iris 时走作者的普通文字路径。
  a=a.replace('import com.github.squi2rel.vp.mixin.client.GuiTextPipelineAccessor;', '')
     .replace(/    static \{\s+if \(IRIS_LOADED\)[^]*?\n    \}/,'')
     .replace(/if \(!IRIS_LOADED\) return true;[^]*?\n    \}/, 'return !IRIS_LOADED;\n    }')
     .replace(/RenderPipelines\.register\(\s*RenderPipeline\.builder\(GuiTextPipelineAccessor\.cloudvideo\$getWorldTextSnippet\(\)\)([^]*?)\.build\(\)\);/,api+'Graphics264.worldText()$1.build();')
 }
 if(file.endsWith('/ClientDanmakuRenderer.java')){
  a=a.replace('music && layer.pipeline() == RenderPipelines.TEXT_GRAYSCALE_POLYGON_OFFSET','music && drawable.textureView() != null')
     .replace('if (label.startsWith("cloudvideo:")) {','if (label.startsWith("cloudvideo:") && layer == net.minecraft.client.renderer.rendertype.RenderTypes.textGrayscalePolygonOffset(Identifier.parse(label))) {')
 }
 if(file.endsWith('/MusicScreenOverlay.java'))a=a.replace(/(row|fitted)\.getString\(\)/g,'$1.getString(Integer.MAX_VALUE)')
 if(file.endsWith('/MusicGlyphUploadMixin.java')){
  a=a.replace(/Lcom\/mojang\/renderpearl\/api\/commands\/CommandEncoder;writeToTexture\([^"]+/, 'Lcom/mojang/blaze3d/platform/NativeImage;writeToGpuTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTexture;IIII)V')
     .replace('CommandEncoder encoder, GpuTexture texture, NativeImage mask','NativeImage mask, CommandEncoder encoder, GpuTexture texture')
     .replace(/encoder.writeToTexture\(texture, (mask|rgba),/g,'$1.writeToGpuTexture(encoder, texture,')
 }
 a=a.replaceAll('com.mojang.renderpearl.api.pipeline.RenderPipeline','com.mojang.blaze3d.pipeline.RenderPipeline')
    .replaceAll('net.minecraft.client.renderer.RenderPipelines','net.minecraft.client.renderer.pipeline.RenderPipelines')
    .replaceAll('RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)',api+'Graphics264.textured()')
    .replaceAll('RenderSetup.builder(', 'RenderSetup.nonOitBuilder(')
    .replaceAll('return RenderPipelines.register(builder.build());','return builder.build();')
    .replaceAll('RenderPipelines.register(', 'net.minecraft.client.gui.GuiPipeline.of(() -> ')
    .replaceAll('com.mojang.blaze3d.pipeline.RenderPipeline pipeline()', 'net.minecraft.client.gui.GuiPipeline pipeline()')
    .replaceAll('RenderPipelines.GUI_TEXTURED','net.minecraft.client.gui.GuiPipeline.TEXTURED')
    .replace(/(void extract(?:Widget)?RenderState\(GuiGraphicsExtractor (\w+)), int mouseX, int mouseY, float delta\) \{/g,'$1) {\n        int mouseX = $2.mouseX(), mouseY = $2.mouseY();\n        float delta = $2.partialTicks();')
    .replace(/\.extractRenderState\((context|graphics), .*?, delta\);/g,'.extractRenderState($1);')
    .replaceAll(/(\w+)\.visible = (.*);/g,'$1.setVisible($2);')
    .replaceAll('!item.visible)', '!item.isVisible())')
    .replaceAll(/(clipped|lines.get\(i\)|font.substrByWidth\(controls, Math.max\(1, width - 36\)\))\.getString\(\)/g,'$1.getString(Integer.MAX_VALUE)')
    .replaceAll('addRenderableOnly((',api+'Graphics264.add(this, (')
    .replaceAll('import net.minecraft.client.renderer.texture.DynamicTexture;', 'import '+api+'DynamicTexture;')
    .replaceAll('.getTextureManager().register(','.getTextureManager().registerProvider(')
    .replaceAll('import net.minecraft.client.renderer.texture.AbstractTexture;', 'import net.minecraft.client.renderer.texture.TextureHandle;')
    .replaceAll('AbstractTexture texture =','TextureHandle texture =')
    .replaceAll('texture.getTextureView()', 'texture.textureView()').replaceAll('texture.getSampler()', 'texture.sampler()')
    .replaceAll('texture.getTexture() instanceof com.mojang.renderpearl.backend.opengl.GlTexture','texture.textureView().texture() instanceof com.github.squi2rel.vp.mixin.client.GlId')
    .replaceAll('import com.mojang.renderpearl.backend.opengl.GlTexture;', 'import com.github.squi2rel.vp.mixin.client.GlId;')
    .replaceAll('instanceof GlTexture texture','instanceof GlId texture')
    .replaceAll(/(texture|glTexture)\.glId\(\)/g,'$1.cloudvideo$id()')
 if(file.endsWith('/HudMixin.java'))a=a.replace('graphics, DeltaTracker delta','graphics').replace('graphics, delta','graphics, graphics.deltaTracker()')
 if(file.endsWith('/CloudVideoSkin.java'))a=a.replace(/\bRenderPipeline (?!\.)/g,'net.minecraft.client.gui.GuiPipeline ')
 if(file.endsWith('/CloudVideoCovers.java'))a=a.replace('sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);','')
 a=a.replaceAll('RenderPipeline pipeline, GpuTextureView','net.minecraft.client.gui.GuiPipeline pipeline, GpuTextureView')
    .replace(/void extractBackground\(GuiGraphicsExtractor (\w+), int mouseX, int mouseY, float delta\) \{/g,'void extractBackground(GuiGraphicsExtractor $1) {')
    .replace(', "renderOit"', '')
 return a.replaceAll(/extractBackground\((context|graphics), .*?, delta\);/g,'extractBackground($1);')
}
