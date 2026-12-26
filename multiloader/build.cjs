// 离线构建。依赖清单由本地缓存提供，绝不把游戏类打入模组。
const fs=require('node:fs'),cp=require('node:child_process'),path=require('node:path')
const {generate,version,base}=require('./sources.cjs')
const env=require('../work/env.json')
const jdk=process.env.JAVA_HOME||'../../.tools/jdk25/jdk-25.0.4.1+1'
const targets=['1.21.11','26.1','26.1.1','26.1.2','26.2','26.3','26.4','26.4.1']
const mkdir=p=>fs.mkdirSync(p,{recursive:true})
const write=(p,data)=>{mkdir(path.dirname(p));fs.writeFileSync(p,data)}
const run=(name,args,cwd='.')=>cp.execFileSync(path.resolve(jdk,'bin',name+(process.platform==='win32'?'.exe':'')),args,{cwd,stdio:'inherit'})
const output=process.env.CLOUDVIDEO_OUTPUT || 'build/compat'
const fabricOnly=process.argv.includes('--fabric-only')
mkdir(output)
function compile(out,release,libs,files) {
 const args=['--release',String(release),'-proc:none','-encoding','UTF-8','-d',out,'-cp',libs.join(path.delimiter),...files]
 write(out+'.args',args.map(x=>JSON.stringify(x)).join('\n'))
 run('javac',['-J-Duser.language=en','@'+out+'.args'])
}
function copy(from,to) {if(fs.existsSync(from))fs.cpSync(from,to,{recursive:true})}
function archive(file,classes,manifest) {
 const args=['--create','--file',file]
 if(manifest)args.push('--manifest',manifest)
 for(let dir of classes)args.push('-C',dir,'.')
 run('jar',args)
}
function fabricClasses(dir,classes,libs,release,sources,config,mixins) {
 // 旧 MixinExtras 读取 @Redirect.at 时只接受单个 @At。使用旧注解签名编译，新版仍可读取。
 const compat='work/lib/sponge-mixin-0.17.0+mixin.0.8.7.jar'
 if(!fs.existsSync(compat))throw Error('请按 docs/compatibility.md 准备 '+compat)
 if(require('node:crypto').createHash('sha256').update(fs.readFileSync(compat)).digest('hex')!=='e7889fcd185e4199052dcbcf0fe2128581cbf8630aea7feb37429667b1ba49a9')
  throw Error('Fabric Mixin 编译依赖校验失败 '+compat)
 const out=dir+'/fabric-classes'
 copy(classes,out)
 const hooks=sources.filter(file=>/\/(MusicGlyphUploadMixin|CloudVideoGuiGlyphMixin)\.java$/.test(file))
 hooks.push('multiloader/fabric/'+base+'mixin/client/FabricResourcesMixin.java')
 compile(out,release,[compat,classes,...libs],hooks)
 write(out+'/'+config,JSON.stringify({...mixins,client:[...mixins.client,'FabricResourcesMixin']},null,2))
 return out
}
function client(mc) {
 const old=mc==='1.21.11',release=old?21:25
 const dir=fs.mkdtempSync('work/matrix-'+mc+'-')
 const {sources,layer}=generate(mc,dir+'/src')
 const libs=[...env.versions[mc],'work/dec.jar','work/core.jar',...env.common.filter(x=>/annotations|mixin|asm-|jspecify|fabric-loader/.test(x))]
 const classes=dir+'/classes'
 if(mc==='26.3')libs.push('work/iris.jar')
 compile(classes,release,libs,sources)
 const backport=old||mc.startsWith('26.1')||mc==='26.2'
 const mixinBase=backport?(old?'':'fabric-26.2/'):layer
 const mixins=JSON.parse(fs.readFileSync(mixinBase+'src/client/resources/videoplayer.client.mixins.json'))
 if(backport)mixins.client.push('SubmitNodeCollectionMixin','MusicGlyphStitcherMixin','MusicGlyphUploadMixin','GuiTextPipelineAccessor','CloudVideoGuiGlyphMixin')
 if(backport&&!old)mixins.client.push('KeyboardHandlerMixin')
 mixins.client=mixins.client.filter(n=>fs.existsSync(classes+'/'+base+'mixin/client/'+n+'.class'))
 mixins.client.push('ClientLifecycleMixin','ConnectionMixin','IncomingMixin','PayloadCodecMixin','KeyAccess','WorldSubmissionMixin','HudMixin','RenderTypeAccess')
 if(!mc.startsWith('26.4'))mixins.client.push('PipelineAccess')
 else mixins.client.push('ScreenAccess','GlId')
 mixins.client.push(old?'ClipAccess':'WorldExtractionMixin')
 for(const name of mixins.client)if(!fs.existsSync(classes+'/'+base+'mixin/client/'+name+'.class'))throw Error(name)
 const config='videoplayer.client.mixins.json'
 copy('src/main/resources/assets',classes+'/assets')
 copy('src/client/resources',classes)
 if(layer)copy(layer+'src/client/resources',classes)
 if(backport){
  // 旧版使用 Mojang 预处理器和按名称链接的顶点输出。
  const shaders=classes+'/assets/cloudvideo/shaders/core'
  for(const file of fs.readdirSync(shaders).filter(f=>f.endsWith('.fsh'))){
   const code=fs.readFileSync(shaders+'/'+file,'utf8').replaceAll('#include <minecraft:', '#moj_import <minecraft:')
     .replace(/layout\(std140\)\s*uniform\s+DynamicTransforms\s*\{[^}]*\};/g,'#moj_import <minecraft:dynamictransforms.glsl>')
     .replace(/^#extension GL_ARB_separate_shader_objects : require.*$/gm,'')
     .replace(/layout\(location = \d+\) (in|out) /g,'$1 ')
   write(shaders+'/'+file,code)
  }
 }
 write(classes+'/'+config,JSON.stringify(mixins,null,2))
 copy('LICENSE',classes+'/META-INF/LICENSE_CloudVideo')
 for(let [jar,folder] of [['core','com/google/zxing'],['dec','org/brotli']]){
  run('jar',['xf',path.resolve('work/'+jar+'.jar'),folder],classes)
 }
 for(let loader of fabricOnly?['Fabric']:['Fabric','Forge','NeoForge']){
  if(loader==='Fabric' && mc==='26.3')continue
  const meta=dir+'/'+loader
  const file=output+'/CloudVideo-'+loader+'-'+mc+'-'+version+'.jar'
  let manifest,content=classes
  if(loader==='Fabric'){
   content=fabricClasses(dir,classes,libs,release,sources,config,mixins)
   const fabric=JSON.parse(fs.readFileSync('src/main/resources/fabric.mod.json'))
   delete fabric.entrypoints
   delete fabric.suggests
   fabric.environment='client'
   fabric.contact.sources='https://github.com/xWtree/CloudVideo'
   fabric.version=version
   fabric.mixins=[config]
   fabric.depends={fabricloader:'>=0.17.3',minecraft:'='+mc,java:'>='+release}
   write(meta+'/fabric.mod.json',JSON.stringify(fabric,null,2))
  }else{
   const neo=loader==='NeoForge'
   const mod='net.'+(neo?'neoforged':'minecraftforge')+'.fml.common.Mod'
   const entry=dir+'/'+loader+'Entry.java'
   write(entry,'package com.github.squi2rel.vp;\n@'+mod+'("videoplayer")\npublic final class '+loader+'Entry {}\n')
   const neoApi=fs.existsSync('work/neo13.jar')?'work/neo13.jar':'work/lib/neo-loader.jar'
   compile(meta,release,[neo?neoApi:mc==='26.4.1'?'work/forge2641.jar':'work/fml.jar'],[entry])
   let toml=['modLoader="javafml"','loaderVersion="[1,)"','license="AGPL-3.0-only"','[[mods]]','modId="videoplayer"','version="'+version+'"','displayName="CloudVideo"','authors="squi2rel, cloudfl4re, xiaota888"','description="CloudVideo client"']
   if(!neo)toml.push('displayTest="IGNORE_ALL_VERSION"')
   else toml.push('[[mixins]]','config="'+config+'"')
   toml.push('[[dependencies.videoplayer]]','modId="minecraft"',neo?'type="required"':'mandatory=true','versionRange="['+mc+']"','ordering="NONE"','side="CLIENT"')
   write(meta+'/META-INF/'+(neo?'neoforge.':'')+'mods.toml',toml.join('\n')+'\n')
   if(!neo){
    manifest=dir+'/forge.mf'
    write(manifest,'Manifest-Version: 1.0\nMixinConfigs: '+config+'\n\n')
   }
  }
  if(old&&loader==='Fabric'){
   const input=dir+'/named.jar'
   archive(input,[content,meta])
   run('java',['-cp',env.common.join(path.delimiter),'net.fabricmc.tinyremapper.Main',input,file,env.mappings,'named','intermediary',...env.versions[mc],'--mixin'])
  }else archive(file,[content,meta],manifest)
 }
 console.log('Built '+mc)
}
function server(api){
 const dedicated=api==='26.4.1'
 const dir=fs.mkdtempSync('work/server-')
 const common=dedicated?['work/paper2641.jar','work/adventure5.jar',...env.common.filter(x=>!x.includes('paper-api'))]:env.common
  // Dominion 是软依赖，只参与编译，运行时使用服务端插件提供的 API。
  compile(dir+'/classes',dedicated?25:21,['work/lib/DominionAPI-4.9.7.jar','work/bs.jar','work/dec.jar',...common],require('./server-sources.cjs'))
 const resources='paper-plugin-26.3/src/main/resources/'
 copy('paper-plugin/src/main/resources/lang',dir+'/classes/lang')
 copy(resources,dir+'/classes')
 for(const file of ['bilibili-messages.properties','native-downloads.json'])copy('src/main/resources/assets/videoplayer/'+file,dir+'/classes/assets/videoplayer/'+file)
 copy('LICENSE',dir+'/classes/META-INF/LICENSE_CloudVideo')
 write(dir+'/classes/plugin.yml',fs.readFileSync(resources+'plugin.yml','utf8').replace('$'+'{version}',version).replace('$'+'{apiVersion}',api)
   .replace('最低服务端 API：26.3','最低服务端 API：'+api)
   .replace('libraries:', 'libraries:\n  # Bukkit 传统颜色消息转换，由核心的库加载器下载。\n  - net.kyori:adventure-text-serializer-legacy:4.26.1\n  # 中文语言文件的 MiniMessage 模板及纯文本回退。\n  - net.kyori:adventure-text-minimessage:4.26.1\n  - net.kyori:adventure-text-serializer-plain:4.26.1'))
 archive(output+'/CloudVideo-Server-'+(dedicated?api+'-':'')+version+'.jar',[dir+'/classes'])
}
const requested=process.argv.slice(2).filter(arg=>arg!=='--fabric-only')
for(let target of requested.length?requested:fabricOnly?targets:[...targets,'server']){
 if(fabricOnly && (target==='26.3'||target==='server'))continue
 if(target==='server')for(const api of ['1.21.11','26.4.1'])server(api)
 else if(targets.includes(target))client(target)
 else throw Error('未知目标 '+target)
}
