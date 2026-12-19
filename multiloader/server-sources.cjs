const fs=require('node:fs')
const files=p=>fs.readdirSync(p,{recursive:true}).filter(x=>x.endsWith('.java')).map(x=>x.split(require('path').sep).join('/'))
// 仅在补充包中使用兼容类。其余源码及权限逻辑跟随作者版本。
const sources=new Map()
for(const root of ['src/main/java','paper-plugin/src/main/java','multiloader/server']){
 for(const file of files(root)){
  if(root==='src/main/java' && (file.startsWith('android/')||['MinecraftTexts.java','VideoPayload.java','ClientMessageBridge.java'].includes(require('path').basename(file))))continue
  sources.set(file,root+'/'+file)
 }
}
module.exports=[...sources.values()]
