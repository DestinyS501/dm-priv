package dev.dm.spotify;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import java.util.*;

/** SkyBlock item identity in the same form SkyHanni's trackers store (NAME;N for pets/books/runes). */
final class SkyItems {
    private SkyItems(){}
    static CompoundTag data(ItemStack stack){
        if(stack==null||stack.isEmpty())return null;
        var data=stack.get(DataComponents.CUSTOM_DATA);if(data==null)return null;
        var tag=data.copyTag();
        // Modern Hypixel custom data is flat; support the legacy ExtraAttributes wrapper as well.
        return tag.contains("id")?tag:tag.getCompoundOrEmpty("ExtraAttributes");
    }
    static String baseId(CompoundTag tag){return tag==null?"":tag.getStringOr("id","");}
    static String trackerId(ItemStack stack){return trackerId(data(stack));}
    static String trackerId(CompoundTag tag){
        String id=baseId(tag);if(id.isEmpty())return "";
        switch(id){
            case "PET"->{
                try{var info=JsonParser.parseString(tag.getStringOr("petInfo","{}")).getAsJsonObject();
                    String type=info.get("type").getAsString(),tier=info.get("tier").getAsString();
                    int index=Arrays.asList(SkyText.TIERS).indexOf(tier);return index<0?id:type+";"+index;
                }catch(RuntimeException e){return id;}
            }
            case "ENCHANTED_BOOK"->{
                var e=tag.getCompoundOrEmpty("enchantments");
                if(e.size()==1){String k=e.keySet().iterator().next();return k.toUpperCase(Locale.ROOT)+";"+e.getIntOr(k,1);}
                return id;
            }
            case "RUNE","UNIQUE_RUNE"->{
                var r=tag.getCompoundOrEmpty("runes");
                if(r.size()==1){String k=r.keySet().iterator().next();return k.toUpperCase(Locale.ROOT)+"_RUNE;"+r.getIntOr(k,1);}
                return id;
            }
            default->{return id;}
        }
    }

    /** An icon for a tracker ID, for the totem animation when no real stack is at hand. */
    static ItemStack icon(String id){
        var info=SkyData.info(id);
        if(info==null&&id.indexOf(';')>0)info=SkyData.info(id.substring(0,id.indexOf(';')));
        if(info==null)return id.contains(";")?new ItemStack(Items.ENCHANTED_BOOK):new ItemStack(Items.PAPER);
        ItemStack stack;
        if(info.material().equals("SKULL_ITEM")||!info.skin().isEmpty()){
            stack=new ItemStack(Items.PLAYER_HEAD);
            if(!info.skin().isEmpty())try{
                var props=new PropertyMap(ImmutableMultimap.of("textures",info.skinSignature().isEmpty()?new Property("textures",info.skin()):new Property("textures",info.skin(),info.skinSignature())));
                stack.set(DataComponents.PROFILE,ResolvableProfile.createResolved(new GameProfile(UUID.nameUUIDFromBytes(id.getBytes()),"",props)));
            }catch(RuntimeException ignored){}
        }else{
            var item=BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(info.material().toLowerCase(Locale.ROOT))).orElse(Items.PAPER);
            stack=new ItemStack(item);
        }
        if(!info.model().isEmpty())try{stack.set(DataComponents.ITEM_MODEL,Identifier.parse(info.model()));}catch(RuntimeException ignored){}
        return stack;
    }
}
