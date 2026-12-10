package dev.dm.spotify;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Helmet identities verified against the installed SkyHanni CorpseType implementation. */
enum FrozenCorpse {
    LAPIS("Lapis", "LAPIS_ARMOR_HELMET",0x719FFF),
    TUNGSTEN("Tungsten", "MINERAL_HELMET",0xD8E4EB),
    UMBER("Umber", "ARMOR_OF_YOG_HELMET",0xECAA78),
    VANGUARD("Vanguard", "VANGUARD_HELMET",0xFFF0AB);

    final String title,helmet;
    final int color;
    FrozenCorpse(String name,String helmet,int color){this.title=name+" Corpse";this.helmet=helmet;this.color=color;}
    static FrozenCorpse fromHelmetId(String id){
        if(id==null||id.isEmpty())return null;
        for(var kind:values())if(kind.helmet.equals(id))return kind;
        return null;
    }
    static FrozenCorpse fromHelmet(ItemStack stack){
        return fromCustomData(stack.get(DataComponents.CUSTOM_DATA));
    }
    static FrozenCorpse fromCustomData(net.minecraft.world.item.component.CustomData data){
        if(data==null)return null;
        var tag=data.copyTag();
        // Modern Hypixel custom data is flat; support the legacy wrapper as well.
        return fromHelmetId(tag.getStringOr("id",tag.getCompoundOrEmpty("ExtraAttributes").getStringOr("id","")));
    }
    static boolean mineshaftArea(String area){
        if(area==null)return false;
        String name=SlayerData.clean(area).replaceFirst("^[^\\p{L}]+","").trim();
        return name.equalsIgnoreCase("Mineshaft")||name.equalsIgnoreCase("Mineshafts")
            ||name.equalsIgnoreCase("Glacite Mineshaft")||name.equalsIgnoreCase("Glacite Mineshafts");
    }
}
