// 复用 26.3 界面与世界音乐屏幕，保留旧版本的窗口、相机和播放器后端。
exports.include=(file,legacy)=>{
 if(/\/(ExternalGlTexture|AbstractCameraPlayer|MpvVideoBackend|FramebufferBackedTexture|SdlWindowEventFilter|GpuDeviceAccessor|GlDeviceAccessor|WindowMixin|WorldRendererMixin|GameRendererMixin|MinecraftClientMixin|CameraMixin|PBOManager|CameraRenderer|VpInputTexts|IrisCompat)\.java$/.test(file))return false
 if(legacy&&/\/(VideoPlayerMain|VideoPayload|ClientMessageBridge|DrawContextAccessor|GameRendererTargetAccessor|GameRendererAccessor|KeyboardHandlerMixin|ClientPlayNetworkHandlerMixin)\.java$/.test(file))return false
 return true
}
exports.adapt=(file,a,mc)=>{
 const old=mc==='1.21.11'
 // 早期版本由世界提交队列绘制屏幕，保留独立快照用于名称牌遮挡。
 if(file.endsWith('/FrameRenderSnapshot.java'))a=a
  .replace(/^import .*\.(StagedVertexBuffer|PreparedRenderType);$/gm,'')
  .replace(/    public void draw\(RenderTarget[^]*?\n    \}\n/,'')
 if(file.endsWith('/ScreenRenderer.java'))a=a
  .replace(/    public static void drawScreensAfterWorld\([^]*?\n    \}\n/,'')
  .replace('frameSnapshot.submit(context.submitNodeCollector());','screenSnapshot.submit(context.submitNodeCollector());\n        frameSnapshot.submit(context.submitNodeCollector());')
 if(file.endsWith('/SubmitNodeCollectionMixin.java') && mc!=='26.2'){
  a=a.replace('int light, CameraRenderState','int light, double distance, CameraRenderState')
  if(old)a=a.replace('state.level.CameraRenderState','state.CameraRenderState')
 }
 a=a.replaceAll('com.mojang.renderpearl.api.commands.CommandEncoder','com.mojang.blaze3d.systems.CommandEncoder')
 .replaceAll('com.mojang.renderpearl.api.pipeline.PrimitiveTopology','com.mojang.blaze3d.PrimitiveTopology')
 .replaceAll('com.mojang.renderpearl.api.','com.mojang.blaze3d.')
 .replaceAll('com/mojang/renderpearl/api/commands/CommandEncoder','com/mojang/blaze3d/systems/CommandEncoder')
 .replaceAll('com/mojang/renderpearl/api/','com/mojang/blaze3d/')
 if(file.endsWith('/ScreenRenderer.java'))a=a.replace(/    static \{\s+if \(IRIS_LOADED\)[^]*?\n    \}/,'').replace(/if \(!IRIS_LOADED\) return true;[^]*?\n    \}/,'return !IRIS_LOADED;\n    }')
 if(old)a=a.replaceAll('GuiGraphicsExtractor','GuiGraphics').replaceAll('extractWidgetRenderState','renderWidget').replaceAll('extractRenderState','render').replaceAll('extractBackground','renderBackground').replaceAll('extractTooltip','renderTooltip')
 a=a.replaceAll('com.mojang.renderpearl.backend.opengl.GlTexture','com.mojang.blaze3d.opengl.GlTexture')
 .replaceAll('matrices.rotate(', 'matrices.mulPose(')
 .replace(/@Override\s+public VertexConsumer setUv3\(float u, float v\) \{[^}]*\}/g,'')
 .replace('InputConstants.Type.KEYBOARD','InputConstants.Type.KEYSYM')
 .replace(/return \(org.lwjgl.sdl.SDLMouse.SDL_GetMouseState[^]*?!= 0;/,'return org.lwjgl.glfw.GLFW.glfwGetMouseButton(CLIENT.getWindow().handle(), 0) == 1;')
 // 1.21.11 和 26.1 使用强度纹理，上传接口还包含源区域的四个参数。
 if(mc!=='26.2'){
  a=a.replaceAll('WORLD_TEXT_SNIPPET','TEXT_SNIPPET').replaceAll('GUI_TEXT_GRAYSCALE','GUI_TEXT_INTENSITY')
  .replaceAll('TEXT_GRAYSCALE_POLYGON_OFFSET','TEXT_INTENSITY')
  if(file.endsWith('/MusicGlyphUploadMixin.java'))a=a.replace(';IIII)V',';IIIIIIII)V').replace('int x, int y)', 'int x, int y, int width, int height, int sx, int sy)').replaceAll('layer, x, y);','layer, x, y, width, height, sx, sy);')
 }
 if(old){
  a=a.replaceAll('net.minecraft.client.renderer.state.gui','net.minecraft.client.gui.render.state')
  .replaceAll('.addGuiElement(','.submitGuiElement(')
  .replaceAll(/\b(context|graphics|g)\.text\(/g,'$1.drawString(').replaceAll('context.outline(', 'context.renderOutline(')
  .replace('void setFilter(Predicate<String>', 'public void setFilter(Predicate<String>')
  .replaceAll('CameraRenderer.isRendering()', 'CameraRenderer.rendering')
  .replaceAll(/\.(sendSystemMessage|sendOverlayMessage)\(([^;]*?)\);/g,(_,type,args)=>'.displayClientMessage('+args+', '+(type==='sendOverlayMessage')+');')
  .replaceAll('HttpResponse.BodySubscribers.limiting(', 'com.github.squi2rel.vp.platform.LimitedResponse.wrap(')
  .replace(/^import com.mojang.blaze3d.pipeline.(ColorTargetState|DepthStencilState);$/gm,'')
  .replaceAll('.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))','.withBlend(BlendFunction.TRANSLUCENT)')
  .replaceAll('.withDepthStencilState(DepthStencilState.DEFAULT)','')
 }
 if(mc!=='26.2')a=a.replaceAll('gameRenderer.mainCamera()','gameRenderer.getMainCamera()')
 if(old&&file.endsWith('/VideoPlayerClient.java'))a=a.replace('ChatFormatting.RED)), false);','ChatFormatting.RED), false));')
 if(file.endsWith('/MpvVideoBackend.java')){
  const mpv=require('fs').readFileSync('fabric-26.3/src/client/java/com/github/squi2rel/vp/video/MpvVideoBackend.java','utf8').replaceAll('\r','')
  const method=mpv.match(/    void setScreenAudioFilter\([^]*?\n    \}/)[0]
  // 旧版渲染后端仍需向 MPV 事件线程交付单条循环指令。
  if(!a.includes('void setRepeatOne(')){
   const repeat=mpv.match(/    void setRepeatOne\([^]*?\n    \}/)[0]
   a=a.replace('    private volatile boolean loaded;', '    private volatile boolean loaded;\n    private volatile boolean repeatOne;')
      .replace('    @Override\n    public void setVolume', repeat+'\n\n    @Override\n    public void setVolume')
  }
  if(!a.includes('void setRepeatOne('))throw Error('MPV 单条循环适配失败 '+mc)
  // 纯音频没有视频帧，音乐界面须使用 MPV 的媒体加载和释放状态。
  const active=mpv.match(/    @Override\n    public boolean hasActiveMedia\(\) \{[^]*?\n    \}/)[0]
  if(!a.includes('boolean hasActiveMedia()'))a=a.replace('    @Override\n    public boolean hasVideoFrame()',active+'\n\n    @Override\n    public boolean hasVideoFrame()')
  if(!a.includes('boolean hasActiveMedia()'))throw Error('MPV 媒体状态适配失败 '+mc)
  a=a.replace(/    @Override\n    public void setVolume/, method+'\n\n    @Override\n    public void setVolume')
 }
 return a
}
