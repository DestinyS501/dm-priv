package dev.dm.spotify;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

final class CorpseChecks {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Corpse check "+checks);}
    private static CustomData helmet(String id,boolean legacy){
        var tag=new CompoundTag();
        if(legacy){var extra=new CompoundTag();extra.putString("id",id);tag.put("ExtraAttributes",extra);}else tag.putString("id",id);
        return CustomData.of(tag);
    }
    static int run(){
        checks=0;
        for(var kind:FrozenCorpse.values()){
            check(FrozenCorpse.fromHelmetId(kind.helmet)==kind);
            check(FrozenCorpse.fromCustomData(helmet(kind.helmet,false))==kind);
            check(FrozenCorpse.fromCustomData(helmet(kind.helmet,true))==kind);
            check(kind.title.endsWith(" Corpse"));
            check(FrozenCorpse.fromHelmetId(kind.helmet+"_BOOTS")==null);
        }
        check(FrozenCorpse.fromHelmet(ItemStack.EMPTY)==null);
        check(FrozenCorpse.fromCustomData(CustomData.of(new CompoundTag()))==null);
        check(FrozenCorpse.fromCustomData(helmet("TUNGSTEN_KEY",false))==null);
        check(FrozenCorpse.fromCustomData(helmet("ARMOR_OF_YOG_CHESTPLATE",false))==null);
        check(FrozenCorpse.fromCustomData(null)==null);
        check(FrozenCorpse.fromHelmetId(null)==null);
        check(FrozenCorpse.fromHelmetId("")==null);
        check(FrozenCorpse.fromHelmetId("Umber Corpse")==null);
        check(FrozenCorpse.mineshaftArea("Mineshaft"));
        check(FrozenCorpse.mineshaftArea("Glacite Mineshaft"));
        check(FrozenCorpse.mineshaftArea("Glacite Mineshafts"));
        check(FrozenCorpse.mineshaftArea("Mineshafts"));
        check(FrozenCorpse.mineshaftArea("§7⏣ §bGlacite Mineshafts"));
        check(FrozenCorpse.mineshaftArea("\uE001 Glacite Mineshafts"));
        check(FrozenCorpse.mineshaftArea("  glacite mineshaft  "));
        check(!FrozenCorpse.mineshaftArea("You entered a Glacite Mineshaft!"));
        check(!FrozenCorpse.mineshaftArea("Party > Someone: Glacite Mineshaft"));
        check(!FrozenCorpse.mineshaftArea("Dwarven Mines"));
        check(!FrozenCorpse.mineshaftArea("Dwarven Base Camp"));
        check(!FrozenCorpse.mineshaftArea("Hub"));
        check(!FrozenCorpse.mineshaftArea(null));
        var pos=new net.minecraft.world.phys.Vec3(3,4,5);
        var normal=new net.minecraft.world.phys.AABB(2.75,4,4.75,3.25,6,5.25);
        var highlighted=CorpseHighlight.bounds(normal,pos);
        check(highlighted!=null&&highlighted.contains(normal.getCenter()));
        check(highlighted.getXsize()>normal.getXsize());
        check(highlighted.getYsize()>normal.getYsize());
        var marker=CorpseHighlight.bounds(new net.minecraft.world.phys.AABB(pos,pos),pos);
        check(marker!=null&&marker.getXsize()>.5&&marker.getYsize()>.5&&marker.getZsize()>.5);
        check(CorpseHighlight.bounds(normal,new net.minecraft.world.phys.Vec3(Double.NaN,4,5))==null);
        check(CorpseHighlight.bounds(new net.minecraft.world.phys.AABB(0,0,0,100,100,100),pos)==null);
        var oldSettings=new com.google.gson.Gson().fromJson("{\"enabled\":true,\"throughWalls\":false,\"distance\":true,\"scale\":0.9}",CorpseEsp.Settings.class);
        check(oldSettings.labelBackground&&oldSettings.outline&&oldSettings.fill);
        check(oldSettings.fillOpacity==.2);
        check(oldSettings.enabled&&!oldSettings.throughWalls&&oldSettings.distance&&oldSettings.scale==.9);
        var location=new MineshaftLocation.State();Object connection=new Object(),level=new Object(),next=new Object();
        check(location.read(connection,level,0)==null);
        location.packet(connection,level,"SKYBLOCK","mineshaft",0);
        check(Boolean.TRUE.equals(location.read(connection,level,10_000_000_000L)));
        check(location.read(connection,next,10_000_000_000L)==null);
        location.packet(connection,null,"SKYBLOCK","mineshaft",20_000_000_000L);
        check(location.read(connection,null,20_000_000_001L)==null);
        check(Boolean.TRUE.equals(location.read(connection,next,20_500_000_000L)));
        location.packet(connection,next,"SKYBLOCK","mining_3",21_000_000_000L);
        check(Boolean.FALSE.equals(location.read(connection,next,21_000_000_001L)));
        location.packet(connection,next,"BEDWARS","mineshaft",22_000_000_000L);
        check(Boolean.FALSE.equals(location.read(connection,next,22_000_000_001L)));
        check(location.read(new Object(),next,22_000_000_002L)==null);
        location.packet(connection,level,"SKYBLOCK","mineshaft",30_000_000_000L);
        check(Boolean.TRUE.equals(location.read(connection,next,30_100_000_000L)));
        location.clear();check(location.read(connection,next,30_100_000_001L)==null);
        return checks;
    }
}
