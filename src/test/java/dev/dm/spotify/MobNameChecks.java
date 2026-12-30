package dev.dm.spotify;

import java.util.*;
import org.objectweb.asm.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;

final class MobNameChecks {
    static int run(){int n=0;
        for(String mob:List.of("§8[§7Lv50§8] §cEnderman §a9,000/9,000§c❤","[Lv100] Crypt Ghoul 2,000/2,000❤","[Lv 75] Golden Ghoul 45k❤","[Lv250] Jawbus 100M❤","[Lv1] TRACKABLE Rabbit")){
            if(!MobNameRules.hidden(mob))throw new AssertionError("Ordinary mob label remains visible: "+mob);n++;
        }
        var keep=new ArrayList<>(List.of("PlayerName","[VIP] PlayerName 500❤","[Lvl 100] Tiger","Banker CLICK","[Lv100] Atoned Horror V 50M❤","[Lv100] Packmaster Soul V 50M❤","[Lv100] Quazii 10M❤","[Lv100] Typhoeus 10M❤","[Lv100] Cocoon 10M❤","[Lv100] Voidling Devotee 50k❤","[Lv100] Primordial Viscount 1M❤","02:45","PlayerName's SLAYER BOSS","Hits: 20","[Lv100] SLAYER BOSS 10M❤"));
        for(var kind:SlayerData.Kind.values())keep.add("[Lv500] "+kind.boss+" IV 100M❤");
        for(String label:keep){if(MobNameRules.hidden(label))throw new AssertionError("Protected label hidden: "+label);n++;}
        if(MobNameRules.hidden(null)||MobNameRules.hidden("[Lv100] "+"x".repeat(600)))throw new AssertionError("Malformed label should remain unchanged");n++;
        if(!MobNameRules.outsideDungeons(true,"hub")||!MobNameRules.outsideDungeons(true,"combat_3")||MobNameRules.outsideDungeons(true,"dungeon")||MobNameRules.outsideDungeons(true,"")||MobNameRules.outsideDungeons(false,"hub"))throw new AssertionError("Filter must only apply on a known non-Dungeon SkyBlock island");n++;
        var state=new EntityRenderState();var raw=Component.literal("[Lv50] Enderman 9,000❤");state.nameTag=raw;MobNames.filter(null,state);if(state.nameTag!=raw)throw new AssertionError("Disabled filter must preserve exact state and not consult game APIs");n++;
        try(var in=MobNameChecks.class.getClassLoader().getResourceAsStream("net/minecraft/client/renderer/entity/EntityRenderer.class")){
            var methods=new HashSet<String>();new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9){@Override public MethodVisitor visitMethod(int a,String name,String desc,String s,String[] ex){methods.add(name+desc);return null;}},ClassReader.SKIP_CODE);
            if(!methods.contains("extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V"))throw new AssertionError("Actual name-extraction hook changed");n++;
        }catch(java.io.IOException e){throw new AssertionError(e);}
        return n;
    }
}
