package dev.dm.spotify;

import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.injection.selectors.MemberMatcher;
import org.spongepowered.asm.mixin.injection.struct.MemberInfo;
import java.io.InputStreamReader;
import java.util.*;

/**
 * Every injector selector in DM's mixins must pass Mixin's own parser. A selector Mixin cannot
 * parse (for example a Kotlin hyphenated name such as handlePossibleRareDrop-0mM9I0c written as a
 * literal) fails during class transformation and crashes the game even with require=0 (0.32.0).
 */
final class MixinSelectorChecks {
    private static int checks;
    private static void check(boolean value,String what){checks++;if(!value)throw new AssertionError("Mixin selector check "+checks+": "+what);}
    static int run(){try{return runChecked();}catch(AssertionError e){throw e;}catch(Exception e){throw new AssertionError("Mixin selector check could not read mixins",e);}}
    private static int runChecked()throws Exception{
        checks=0;
        var loader=MixinSelectorChecks.class.getClassLoader();
        var config=JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(loader.getResourceAsStream("spotify-dm.mixins.json")))).getAsJsonObject();
        String pkg=config.get("package").getAsString().replace('.','/');
        var names=new ArrayList<String>();
        for(String key:List.of("client","mixins","server"))if(config.has(key))config.getAsJsonArray(key).forEach(e->names.add(e.getAsString()));
        int selectors=0;
        for(String name:names){
            var cn=new ClassNode();
            try(var in=loader.getResourceAsStream(pkg+"/"+name.replace('.','/')+".class")){check(in!=null,"compiled mixin "+name);new ClassReader(in).accept(cn,0);}
            for(MethodNode mn:cn.methods){
                if(mn.visibleAnnotations==null&&mn.invisibleAnnotations==null)continue;
                var all=new ArrayList<AnnotationNode>();if(mn.visibleAnnotations!=null)all.addAll(mn.visibleAnnotations);if(mn.invisibleAnnotations!=null)all.addAll(mn.invisibleAnnotations);
                for(var ann:all){if(!ann.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/")&&!ann.desc.startsWith("Lcom/llamalad7/mixinextras/injector/"))continue;selectors+=validate(ann,name+"."+mn.name);}
            }
        }
        check(selectors>0,"found injector selectors");
        // The 0.32.0 crash selector is exactly what this check rejects.
        boolean rejected=false;
        try{MemberInfo.parse("handlePossibleRareDrop-0mM9I0c(Ljava/lang/String;IZ)V",null).validate();}catch(Exception e){rejected=true;}
        check(rejected,"Mixin rejects the 0.32.0 literal Kotlin selector");
        return checks;
    }
    /** Validates "method" values and nested @At/@Slice "target" values of one injector annotation. */
    private static int validate(AnnotationNode ann,String where){
        int n=0;
        if(ann.values==null)return 0;
        for(int i=0;i+1<ann.values.size();i+=2){
            String key=(String)ann.values.get(i);Object value=ann.values.get(i+1);
            if(key.equals("method")&&value instanceof List<?> list)for(Object o:list){selector((String)o,where+" method");n++;}
            if(key.equals("target")&&value instanceof String s&&!s.isEmpty()){selector(s,where+" target");n++;}
            if(value instanceof AnnotationNode nested)n+=validate(nested,where);
            if(value instanceof List<?> list)for(Object o:list)if(o instanceof AnnotationNode nested)n+=validate(nested,where);
        }
        return n;
    }
    private static void selector(String s,String where){
        try{
            if(s.contains("/")&&s.matches("(?s).*(^|\\s|=)/.*"))MemberMatcher.parse(s,null).validate();
            else MemberInfo.parse(s,null).validate();
            check(true,where);
        }catch(Exception e){check(false,where+": "+s+" -> "+e.getMessage());}
    }
}
