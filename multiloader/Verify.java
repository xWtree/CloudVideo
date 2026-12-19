import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.util.*;
import java.util.jar.*;
import java.nio.charset.StandardCharsets;

public class Verify {
    static int errors;
    static int checks;
    static String context;
    static void check(boolean pass, String info) {
        checks++;
        if (!pass) {
            errors++;
            System.err.println(context + " " + info);
        }
    }
    static byte[] read(JarFile jar, String path) throws Exception {
        var entry = jar.getJarEntry(path);
        if (entry == null) throw new IllegalStateException(jar.getName()+" missing "+path);
        try(var in=jar.getInputStream(entry)){return in.readAllBytes();}
    }
    static String text(JarFile jar,String path)throws Exception {
        return new String(read(jar,path),StandardCharsets.UTF_8);
    }
    static ClassNode cls(JarFile jar,String name)throws Exception {
        var node = new ClassNode();
        new ClassReader(read(jar,name+".class")).accept(node,ClassReader.SKIP_CODE);
        return node;
    }
    static Object prop(AnnotationNode a,String key){
        if(a.values!=null)for(int i=0;i<a.values.size();i+=2)if(key.equals(a.values.get(i)))return a.values.get(i+1);
        return null;
    }
    static List<?> list(Object o){return o==null?List.of():o instanceof List<?> l?l:List.of(o);}
    static void mixin(JarFile jar,JarFile game,String name)throws Exception{
        String base="com/github/squi2rel/vp/mixin/client/";
        ClassNode hook=cls(jar,base+name);
        if(name.equals("VoxyThreadUtilsMixin"))return;
        var a=hook.invisibleAnnotations.stream().filter(x->x.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
        String target=prop(a,"value")!=null?((Type)list(prop(a,"value")).getFirst()).getInternalName():list(prop(a,"targets")).getFirst().toString().replace('.','/');
        if(game.getJarEntry(target+".class")==null){check(false,"missing "+target);return;}
        var owner=cls(game,target);
        for(var method:hook.methods){
            if(method.visibleAnnotations==null)continue;
            for(var ann:method.visibleAnnotations){
                if(ann.desc.endsWith("/Accessor;")){
                    String field=(String)prop(ann,"value");
                    check(owner.fields.stream().anyMatch(x->x.name.equals(field)),name+" field "+field);
                }
                Object names=ann.desc.endsWith("/Invoker;")?prop(ann,"value"):prop(ann,"method");
                for(Object raw:list(names)){
                    String selector=raw.toString();
                    if(selector.equals("<init>"))continue;
                    String prefix=method.desc.split("Lorg/spongepowered/asm/mixin/injection/callback/")[0];
                    boolean isInject=ann.desc.endsWith("/Inject;");
                    boolean found=owner.methods.stream().anyMatch(x->(selector.equals(x.name)||selector.equals(x.name+x.desc))
                        && (!isInject||prefix.equals("(")||x.desc.startsWith(prefix+")")));
                    check(found,name+" "+target+" "+selector+" "+method.desc);
                }
            }
        }
    }
    public static void main(String[] args)throws Exception{
        String version=java.nio.file.Files.readAllLines(java.nio.file.Path.of("gradle.properties")).stream()
            .filter(line->line.startsWith("mod_version=")).findFirst().orElseThrow().split("=")[1];
        String output=System.getenv().getOrDefault("CLOUDVIDEO_OUTPUT","build/compat");
        for(int i=0;i<args.length;i+=3){
            context=args[i];
            String loader=args[i+1];
            String file=output+"/CloudVideo-"+loader+"-"+context+"-"+version+".jar";
            try(var game=new JarFile(args[i+2]);var jar=new JarFile(file)){
                String mc=context;
                String json=text(jar,"videoplayer.client.mixins.json");
                var matcher=java.util.regex.Pattern.compile("\"(\\w+)\"").matcher(json.split("\"client\"")[1].split("\\]")[0]);
                while(matcher.find())mixin(jar,game,matcher.group(1));
                if(loader.equals("Fabric"))check(text(jar,"fabric.mod.json").contains("\"="+mc+"\""),loader+" mc");
                else{
                    check(text(jar,"META-INF/"+(loader.equals("Forge")?"":"neoforge.")+"mods.toml").contains("["+mc+"]"),loader+" mc");
                    cls(jar,"com/github/squi2rel/vp/"+loader+"Entry");
                    if(loader.equals("Forge"))check("videoplayer.client.mixins.json".equals(jar.getManifest().getMainAttributes().getValue("MixinConfigs")),"manifest");
                }
                if(!mc.startsWith("26.4")&&!mc.equals("26.3")){
                    cls(jar,"com/github/squi2rel/vp/video/MusicScreenOverlay");
                    for(var asset:List.of("font/noto-sans-sc.ttf","font/cloudvideo-ui-semibold.ttf","textures/world/record.png","textures/world/record-lyrics.png","shaders/core/music_screen.fsh","shaders/core/glyph.fsh")){
                        check(jar.getJarEntry("assets/cloudvideo/"+asset)!=null,asset);
                    }
                    for(var shader:jar.stream().filter(e->e.getName().startsWith("assets/cloudvideo/shaders/")&&e.getName().endsWith(".fsh")).toList()){
                        String source=text(jar,shader.getName());
                        check(!source.contains("#include")&&!source.contains("uniform DynamicTransforms"),shader.getName());
                    }
                }
                var client=read(jar,"com/github/squi2rel/vp/VideoPlayerClient.class");
                check(client[7]==(mc.startsWith("1.")?65:69),"bytecode");
                check(jar.stream().noneMatch(e->e.getName().startsWith("net/minecraft/")),"game included");
                cls(jar,"com/github/squi2rel/vp/network/VideoProtocol");
            }
        }
        for(String api:List.of("1.21.11","26.4.1"))try(var jar=new JarFile(output+"/CloudVideo-Server-"+(api.equals("26.4.1")?api+"-":"")+version+".jar")){
            context="Server "+api;
            check(read(jar,"com/github/squi2rel/vp/VideoPlayerPaperPlugin.class")[7]==(api.equals("26.4.1")?69:65),"plugin bytecode");
            String yaml=text(jar,"plugin.yml");
            check(yaml.contains("folia-supported: true")&&yaml.contains("api-version: '"+api+"'")&&yaml.contains(version),"plugin.yml");
            check(jar.stream().noneMatch(e->e.getName().endsWith(".class")&&!e.getName().startsWith("com/github/squi2rel/vp/")),"server third party classes");
        }
        System.out.println(checks+" checks, "+errors+" errors");
        if(errors>0)System.exit(1);
    }
}
