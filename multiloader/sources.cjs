// 按游戏版本选择平台实现，所有组合共用 26.3 的音乐屏幕和界面。
const fs=require('node:fs'), path=require('node:path')
const version=fs.readFileSync('gradle.properties','utf8').match(/^mod_version=(.+)$/m)[1].trim()
const base='com/github/squi2rel/vp/'
function generate(mc,dir) {
 const legacy=mc==='1.21.11', modern=mc==='26.3'||mc.startsWith('26.4')
 const layer='fabric-26.3/'
 const sources=new Map()
 for(const root of new Set(['src/main/java','src/client/java',...(!legacy&&!modern?['fabric-26.2/src/main/java','fabric-26.2/src/client/java']:[]),layer+'src/main/java',layer+'src/client/java','multiloader/java',legacy?'multiloader/legacy':'multiloader/current',mc.startsWith('26.4')?'multiloader/26.4':'multiloader/java'])){
  for(let file of fs.readdirSync(root,{recursive:true})){
   file=file.replaceAll('\\','/')
   if(!file.endsWith('.java'))continue
   if(root==='src/client/java'&&/\/(StartupGuideScreen|VideoManagementScreen|VideoCreationScreen|IdlePlayListScreen|YouTubeAuthScreen)\.java$/.test(file))continue
   if(!modern&&root.startsWith(layer)&&!require('./backport.cjs').include(file,legacy))continue
   if(mc==='26.3' && file.endsWith('/IrisCompat.java')){sources.set(file,root+'/'+file);continue}
   if(/\/(VideoPlayerModMenu|IrisCompat|VivecraftImpl)\.java$/.test(file))continue
   sources.set(file,root+'/'+file)
  }
 }
 sources.set(base+'vivecraft/VivecraftImpl.java','neoforge-1.21.1/src/main/java/'+base+'vivecraft/VivecraftImpl.java')
 let result=[]
 for(let [file,origin] of sources){
  let a=fs.readFileSync(origin,'utf8').replaceAll('\r','')
  if(file.endsWith('/VideoPlayerMain.java'))a=a.replace(' implements ModInitializer','').replace(/FabricLoader.*\.toString\(\)/,'"'+version+'"').replace(/    @SuppressWarnings\("resource"\)[^]*?    private static Thread/,'    private static Thread')
  if(file.endsWith('/VideoPayload.java'))a=a.replace(/    public static void register\(\) [^]*/,'}\n')
  if(a.includes('net.fabricmc.'))a=a.replace(/^import net\.fabricmc\..*;\n/gm,'').replace(/^(package .*;)/m,'$1\nimport com.github.squi2rel.vp.platform.ClientHooks;\nimport com.github.squi2rel.vp.platform.ClientHooks.*;')
  a=a.replace('PlayerLookup.all(current)','current.getPlayerList().getPlayers()')
     .replace('ServerPlayNetworking.send(player, new VideoPayload(bytes))','player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(new VideoPayload(bytes)))')
     .replace(/(?:net\.fabricmc\.loader\.api\.)?FabricLoader\.getInstance\(\)\.getConfigDir\(\)/g, 'java.nio.file.Path.of("config")')
     .replace('FabricLoader.getInstance().isModLoaded("iris");','ClientHooks.present("net.irisshaders.iris.api.v0.IrisApi");')
     .replace('FabricLoader.getInstance().isModLoaded("vivecraft")','ClientHooks.present("org.vivecraft.client_vr.VRState")')
     .replace(/        if \(FabricLoader.getInstance\(\).isModLoaded\("iris"\)\) \{[^]*?\n        \}/,'')
     .replace(' implements ClientModInitializer','')
     .replace(/    @Override\n    public void onInitializeClient/,'    public void onInitializeClient')
     .replace(/    private static void registerExternalTextureReload\(\) \{[^]*?\n    \}/,'')
     .replace('        registerExternalTextureReload();','')
     .replace(/^        (LevelExtractionEvents|LevelRenderEvents|WorldRenderEvents)\..*$/gm,'')
     .replace(/        HudElementRegistry.attachElementAfter\([^]*?\n        \);/,'')
     .replaceAll('ClientCommandManager.','ClientCommands.')
     .replace(/Key(Binding|Mapping)Helper.registerKey(Binding|Mapping)/,'ClientHooks.key')
     .replaceAll('ClientTickEvents.END_CLIENT_TICK.register','ClientHooks.ticks.add')
     .replaceAll('ClientPlayConnectionEvents.DISCONNECT.register','ClientHooks.disconnect.add')
     .replaceAll('ClientPlayConnectionEvents.JOIN.register','ClientHooks.join.add')
     .replaceAll('ClientLifecycleEvents.CLIENT_STOPPING.register','ClientHooks.stop.add')
     .replaceAll('ClientPreAttackCallback.EVENT.register','ClientHooks.attack.add')
     .replaceAll('UseBlockCallback.EVENT.register','ClientHooks.use.add')
     .replaceAll('ClientCommandRegistrationCallback.EVENT.register','ClientHooks.commands')
     .replaceAll('ClientPlayNetworking.registerGlobalReceiver','ClientHooks.receiver')
     .replaceAll('ClientPlayNetworking.send','ClientHooks.send')
     .replaceAll('ClientPlayNetworking.canSend','ClientHooks.canSend')
  a=a.replaceAll('ClientCommands.getActiveDispatcher()', 'ClientHooks.dispatcher')
     .replaceAll('(FabricClientCommandSource) client.player.connection.getSuggestionsProvider()', 'new FabricClientCommandSource()')
     .replaceAll('RenderType.create(', 'com.github.squi2rel.vp.mixin.client.RenderTypeAccess.cloudvideo$create(')
     .replaceAll('context.scissorStack.peek()', '((com.github.squi2rel.vp.mixin.client.ClipAccess)(Object)context).cloudvideo$clip()')
  if(legacy)a=a.replace('player.sendSystemMessage(message);','player.displayClientMessage(message, false);')
  if(!modern)a=require('./backport.cjs').adapt(file,a,mc)
  if(!legacy)a=a.replace(/    @Accessor\("DEBUG_FILLED_SNIPPET"\).*?\n/,'')
  if(!mc.startsWith('26.4'))a=a.replaceAll('RenderPipelines.register(', 'com.github.squi2rel.vp.mixin.client.PipelineAccess.cloudvideo$register(')
    .replaceAll('RenderPipelines.GUI_TEXTURED_SNIPPET','com.github.squi2rel.vp.mixin.client.PipelineAccess.cloudvideo$gui()')
    .replaceAll('RenderPipelines.DEBUG_FILLED_SNIPPET','com.github.squi2rel.vp.mixin.client.PipelineAccess.cloudvideo$debug()')
  if(mc.startsWith('26.1')||legacy){
   if(!legacy&&file.endsWith('/GlDeviceAccessor.java'))continue
   // 26.1.x 的主渲染目标仍由 Minecraft 持有。
   a=a.replace('@Mixin(GameRenderer.class)\npublic interface GameRendererTargetAccessor','@Mixin(net.minecraft.client.Minecraft.class)\npublic interface GameRendererTargetAccessor')
      .replace('(GameRendererTargetAccessor) client.gameRenderer','(GameRendererTargetAccessor) (Object) client')
   a=a.replaceAll('.gui.screen()', '.screen').replaceAll('.gui.setScreen(', '.setScreen(')
    .replace('import com.mojang.blaze3d.PrimitiveTopology;', 'import com.mojang.blaze3d.vertex.VertexFormat;')
    .replace(/\.withVertexBinding\(0, DefaultVertexFormat.POSITION_TEX_COLOR\)\s*\.withPrimitiveTopology\(PrimitiveTopology.QUADS\)/,'.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)')
    .replaceAll(', true, GpuFormat.RGBA8_UNORM)',', true)')
    .replace('import com.mojang.blaze3d.GpuFormat;', 'import com.mojang.blaze3d.textures.TextureFormat;')
    .replaceAll('GpuFormat.RGBA8_UNORM','TextureFormat.RGBA8')
    .replaceAll(/,\s*\(\(GlDeviceAccessor\)[^]*?\.videoplayer\$getFrameBufferCache\(\)/g,'')
    .replace('import com.github.squi2rel.vp.mixin.client.GlDeviceAccessor;','')
  }
  if(file.endsWith('/ClipAccess.java'))a=a.replace('public abstract class ClipAccess','abstract class ClipAccess implements com.github.squi2rel.vp.platform.ClipView')
  else a=a.replaceAll('com.github.squi2rel.vp.mixin.client.ClipAccess','com.github.squi2rel.vp.platform.ClipView')
  if(!legacy)a=a.replace(/    public record WorldRenderContext.*\n/,'')
  if(mc.startsWith('26.1'))a=a.replace('net.minecraft.client.renderer.extract.LevelExtractor','net.minecraft.client.renderer.LevelRenderer').replace('LevelExtractor.class','LevelRenderer.class').replace('method = "extract"', 'method = "extractLevel"').replace('net.minecraft.client.gui.Hud','net.minecraft.client.gui.Gui')
  if(mc.startsWith('26.4')){
   if(/\/(GuiTextPipelineAccessor|CloudVideoGuiGlyphMixin|FramebufferBackedTexture|PipelineAccess|GlDeviceAccessor)\.java$/.test(file))continue
   a=require('./v264.cjs')(file,a)
  }
  const target=dir+'/'+file
  fs.mkdirSync(path.dirname(target),{recursive:true})
  fs.writeFileSync(target,a)
  result.push(target)
 }
 return {sources:result,layer}
}
module.exports={generate,version,base}
