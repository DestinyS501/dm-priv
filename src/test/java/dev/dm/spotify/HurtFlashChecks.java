package dev.dm.spotify;

import com.google.gson.Gson;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.util.*;

/** Verify colour blend endpoints, scope isolation and hooks against the real Minecraft classes. */
final class HurtFlashChecks {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static int run(){
        checks=0;
        var defaults=new Gson().fromJson("{}",HurtFlash.Settings.class);defaults.sanitize();
        check(!defaults.enabled&&defaults.color==0xFF2EB2&&defaults.strength==.5,"new feature is opt-in, with hot-pink preset");
        var saved=new Gson().fromJson("{\"enabled\":true,\"color\":1193046,\"strength\":0.37}",HurtFlash.Settings.class);saved.sanitize();
        check(saved.enabled&&saved.color==0x123456&&saved.strength==.37,"custom saved appearance survives loading");
        saved.color=0xFF123456;saved.strength=Double.NaN;saved.sanitize();
        check(saved.color==0x123456&&saved.strength==.5,"ARGB and invalid strength cannot corrupt overlay pixel");
        check(HurtFlashStyle.strength(-1)==0&&HurtFlashStyle.strength(2)==1&&HurtFlashStyle.strength(Double.POSITIVE_INFINITY)==.5,"strength stays finite and bounded");
        check(HurtFlashStyle.pixel(0xFF2EB2,0)==0xFFFF2EB2,"zero strength leaves original texture fully visible");
        check(HurtFlashStyle.pixel(0xFF2EB2,1)==0x00FF2EB2,"full strength selects pink instead of texture RGB");
        check(HurtFlashStyle.pixel(0xFF2EB2,.5)==0x80FF2EB2,"half strength uses inverse shader alpha and correct ARGB channels");
        int previous=256;
        for(int percentage=0;percentage<=100;percentage++){
            int pixel=HurtFlashStyle.pixel(0x123456,percentage/100d),alpha=pixel>>>24;
            check(alpha<=previous&&(pixel&0xFFFFFF)==0x123456,"increasing strength never fades the chosen hue or swaps RGB channels");previous=alpha;
        }
        for(int row=0;row<16;row++)for(int u=0;u<16;u++){
            int original=u|row<<16;
            check(HurtFlashStyle.coordinates(original,false,true)==original,"disabled flash restores every vanilla coordinate exactly");
            check(HurtFlashStyle.coordinates(original,true,false)==original,"player and armour-stand coordinates remain unchanged");
            int mapped=HurtFlashStyle.coordinates(original,true,true);
            check((mapped&0xFFFF)==u,"white-flash progress coordinate is preserved");
            check(mapped==(row==3?u|1<<16:original),"only vanilla red row is redirected for mobs");
        }
        var feature=DmHome.catalog().stream().filter(f->f.id().equals("hurt-flash")).findFirst().orElseThrow();
        check(feature.category()==DmHome.Category.COMBAT&&feature.toggle()!=null&&feature.open()!=null,"one adjustable card in Combat");
        var renderer=read("net/minecraft/client/renderer/entity/LivingEntityRenderer");
        check(renderer.methods.stream().anyMatch(m->m.name.equals("extractRenderState")&&m.desc.equals("(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V")),"capture hook matches concrete overload, not the Entity bridge");
        var overlay=renderer.methods.stream().filter(m->m.name.equals("getOverlayCoords")&&m.desc.equals("(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)I")).toList();
        check(overlay.size()==1&&(overlay.getFirst().access&Opcodes.ACC_STATIC)!=0,"overlay hook targets one static coordinate method");
        check(calls(overlay.getFirst(),"net/minecraft/client/renderer/texture/OverlayTexture","v")==1&&calls(overlay.getFirst(),"net/minecraft/client/renderer/texture/OverlayTexture","pack")==1,"Minecraft still packs red/white rows through expected atlas");
        var texture=read("net/minecraft/client/renderer/texture/OverlayTexture");
        check(texture.fields.stream().anyMatch(f->f.name.equals("texture")&&f.desc.equals("Lnet/minecraft/client/renderer/texture/DynamicTexture;")),"atlas shadow has the real texture type");
        var ctor=texture.methods.stream().filter(m->m.name.equals("<init>")&&m.desc.equals("()V")).findFirst().orElseThrow();
        check(calls(ctor,"net/minecraft/client/renderer/texture/DynamicTexture","upload")==1,"row is prepared before exactly one vanilla constructor upload");
        var v=texture.methods.stream().filter(m->m.name.equals("v")&&m.desc.equals("(Z)I")).findFirst().orElseThrow();
        check(Arrays.stream(v.instructions.toArray()).anyMatch(n->n.getOpcode()==Opcodes.ICONST_3),"hurt/death row remains 3 in compile-target Minecraft");
        var state=read("net/minecraft/client/renderer/entity/state/LivingEntityRenderState");
        check(state.fields.stream().anyMatch(f->f.name.equals("hasRedOverlay")&&f.desc.equals("Z")),"normal hurt flag remains part of captured state");
        try(var input=HurtFlashChecks.class.getResourceAsStream("/assets/minecraft/shaders/core/entity.fsh")){
            check(input!=null,"vanilla shader available for blend verification");
            String shader=new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            check(shader.contains("mix(overlayColor.rgb, color.rgb, overlayColor.a)"),"strength follows actual inverse-alpha shader blend");
        }catch(java.io.IOException e){throw new AssertionError(e);}
        return checks;
    }
    private static ClassNode read(String path){
        try(var input=HurtFlashChecks.class.getResourceAsStream("/"+path+".class")){
            check(input!=null,"Minecraft target exists: "+path);var node=new ClassNode();new ClassReader(input).accept(node,0);return node;
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }
    private static int calls(MethodNode method,String owner,String name){
        int count=0;for(var node:method.instructions)if(node instanceof MethodInsnNode call&&call.owner.equals(owner)&&call.name.equals(name))count++;return count;
    }
}
