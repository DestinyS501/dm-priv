package dev.dm.spotify;

import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import java.util.*;

/**
 * Estimated value of one SkyBlock item from its custom data: base price plus applied upgrades
 * (recombobulator, potato books, Art of War/Peace, enchantments, reforge stone, gemstones and slot
 * unlocks, stars and master stars, drill parts, scrolls, dyes, skins, runes and the other books).
 * Prices use the configured side (instant sell by default, as the user's SkyHanni setting).
 */
final class ItemValue {
    record Part(String label,double value,int order) {}
    record Result(String id,double total,double base,List<Part> parts) {}
    private static final String[] MASTER={"FIRST_MASTER_STAR","SECOND_MASTER_STAR","THIRD_MASTER_STAR","FOURTH_MASTER_STAR","FIFTH_MASTER_STAR"};
    private ItemValue(){}

    static double price(String id){
        var src=ProfitTrackers.settings().valueSource;
        return Math.max(SkyData.marketPrice(id,src),SkyData.npc(id));
    }

    static Result of(CompoundTag tag){
        String raw=SkyItems.baseId(tag);if(raw.isEmpty())return null;
        String id=SkyItems.trackerId(tag);
        var s=ProfitTrackers.settings();
        var parts=new ArrayList<Part>();
        double base=price(id);
        if(base<=0&&!id.equals(raw))base=price(raw);

        if(tag.getIntOr("rarity_upgrades",0)>0)add(parts,"Recombobulator",price("RECOMBOBULATOR_3000"),1);
        int potato=tag.getIntOr("hot_potato_count",0);
        if(potato>0){
            add(parts,"Hot potato books ×"+Math.min(10,potato),Math.min(10,potato)*price("HOT_POTATO_BOOK"),2);
            if(potato>10)add(parts,"Fuming potato books ×"+(potato-10),(potato-10)*price("FUMING_POTATO_BOOK"),2);
        }
        if(tag.getIntOr("art_of_war_count",0)>0)add(parts,"Art of War",tag.getIntOr("art_of_war_count",0)*price("THE_ART_OF_WAR"),3);
        if(tag.getIntOr("artOfPeaceApplied",0)>0)add(parts,"Art of Peace",tag.getIntOr("artOfPeaceApplied",0)*price("THE_ART_OF_PEACE"),3);
        simple(parts,tag,"wood_singularity_count","Wood singularity","WOOD_SINGULARITY");
        simple(parts,tag,"jalapeno_count","Jalapeño book","JALAPENO_BOOK");
        simple(parts,tag,"polarvoid","Polarvoid books","POLARVOID_BOOK");
        simple(parts,tag,"mana_disintegrator_count","Mana disintegrators","MANA_DISINTEGRATOR");
        simple(parts,tag,"tuned_transmission","Transmission tuners","TRANSMISSION_TUNER");
        if(tag.getIntOr("ethermerge",0)>0)add(parts,"Etherwarp",price("ETHERWARP_MERGER")+price("ETHERWARP_CONDUIT"),4);
        if(tag.getIntOr("divan_powder_coating",0)>0)add(parts,"Divan powder coating",price("DIVAN_POWDER_COATING"),4);

        // Enchantments, priced as books. Silex levels above Efficiency V are counted separately.
        var enchants=new ArrayList<Part>();
        var e=tag.getCompoundOrEmpty("enchantments");
        // Single-enchant books are priced whole as their bazaar book; mixed books add up each enchant.
        boolean book=raw.equals("ENCHANTED_BOOK");
        if(!book||base<=0)for(String name:e.keySet()){
            int level=e.getIntOr(name,0);if(level<=0)continue;
            String upper=name.toUpperCase(Locale.ROOT);
            if(upper.equals("EFFICIENCY")&&!book){if(level>5&&!raw.equals("STONK_PICKAXE"))add(enchants,"Silex ×"+Math.min(5,level-5),Math.min(5,level-5)*price("SIL_EX"),5);continue;}
            double v=price(SkyData.bazaarKey(upper+";"+level));
            if(v>0)add(enchants,"§9"+SkyText.title(upper)+" "+SkyText.toRoman(level),v,5);
        }
        enchants.sort((a,b)->Double.compare(b.value(),a.value()));
        double enchantSum=0;for(var p:enchants)enchantSum+=p.value();
        if(!enchants.isEmpty()){
            parts.add(new Part("Enchantments",enchantSum,5));
            for(int i=0;i<Math.min(enchants.size(),Math.max(0,s.enchantCap));i++)parts.add(new Part("  "+enchants.get(i).label(),enchants.get(i).value(),-1));
            if(enchants.size()>s.enchantCap)parts.add(new Part("  §8+"+(enchants.size()-s.enchantCap)+" more",-1,-1));
        }

        String modifier=tag.getStringOr("modifier","");
        if(!modifier.isEmpty()){
            String stone=SkyData.items().reforgeStones().get(modifier.toLowerCase(Locale.ROOT));
            if(stone!=null)add(parts,"Reforge ("+SkyText.title(modifier)+")",price(stone),6);
        }

        gems(parts,tag,raw);
        stars(parts,tag,raw,s.starCap);

        for(String k:List.of("drill_part_engine","drill_part_fuel_tank","drill_part_upgrade_module")){
            String part=tag.getStringOr(k,"");if(!part.isEmpty())add(parts,SkyData.displayName(part.toUpperCase(Locale.ROOT)),price(part.toUpperCase(Locale.ROOT)),9);
        }
        String power=tag.getStringOr("power_ability_scroll","");if(!power.isEmpty())add(parts,SkyData.displayName(power),price(power),9);
        var scrolls=tag.getListOrEmpty("ability_scroll");
        for(int i=0;i<scrolls.size();i++){String sc=scrolls.getStringOr(i,"");if(!sc.isEmpty())add(parts,SkyData.displayName(sc),price(sc),9);}
        String dye=tag.getStringOr("dye_item","");if(!dye.isEmpty())add(parts,"Dye: "+SkyData.displayName(dye),price(dye),10);
        String skin=tag.getStringOr("skin","");if(!skin.isEmpty())add(parts,"Skin: "+SkyData.displayName(skin),price(skin),10);
        var runes=tag.getCompoundOrEmpty("runes");
        if(!raw.equals("RUNE")&&!raw.equals("UNIQUE_RUNE"))for(String r:runes.keySet()){String rid=r.toUpperCase(Locale.ROOT)+"_RUNE;"+runes.getIntOr(r,1);add(parts,"Rune: "+SkyData.displayName(rid),price(rid),10);}
        String enrich=tag.getStringOr("talisman_enrichment","");if(!enrich.isEmpty())add(parts,"Enrichment",price("TALISMAN_ENRICHMENT_"+enrich.toUpperCase(Locale.ROOT)),10);
        if(raw.equals("PET"))try{
            var info=com.google.gson.JsonParser.parseString(tag.getStringOr("petInfo","{}")).getAsJsonObject();
            if(info.has("heldItem")){String held=info.get("heldItem").getAsString();add(parts,"Pet item: "+SkyData.displayName(held),price(held),10);}
            if(info.has("skin")){String ps="PET_SKIN_"+info.get("skin").getAsString();add(parts,"Pet skin",price(ps),10);}
        }catch(RuntimeException ignored){}

        double total=base;for(var p:parts)if(p.order()>=0&&p.value()>0)total+=p.value();
        return new Result(id,total,base,List.copyOf(parts));
    }
    private static void add(List<Part> parts,String label,double value,int order){if(value>0)parts.add(new Part(label,value,order));}
    private static void simple(List<Part> parts,CompoundTag tag,String key,String label,String id){
        int n=tag.getIntOr(key,0);if(n>0)add(parts,label+(n>1?" ×"+n:""),n*price(id),4);
    }

    private static void gems(List<Part> parts,CompoundTag tag,String raw){
        var gems=tag.getCompoundOrEmpty("gems");if(gems.isEmpty())return;
        double gemSum=0,unlockSum=0;
        for(String slot:gems.keySet()){
            if(slot.endsWith("_gem")||slot.equals("unlocked_slots"))continue;
            Tag v=gems.get(slot);String quality=null;
            if(v instanceof CompoundTag c)quality=c.getStringOr("quality",null);
            else if(v!=null)quality=v.asString().orElse(null);
            if(quality==null||quality.isEmpty())continue;
            String type=gems.getStringOr(slot+"_gem","");
            if(type.isEmpty())type=slot.replaceAll("_\\d+$","");
            gemSum+=price(quality.toUpperCase(Locale.ROOT)+"_"+type.toUpperCase(Locale.ROOT)+"_GEM");
        }
        var info=SkyData.info(raw);
        var unlocked=new HashSet<String>();var list=gems.getListOrEmpty("unlocked_slots");
        for(int i=0;i<list.size();i++)unlocked.add(list.getStringOr(i,""));
        if(info!=null&&!unlocked.isEmpty()&&info.raw().has("gemstone_slots")){
            var counts=new HashMap<String,Integer>();
            for(var el:info.raw().getAsJsonArray("gemstone_slots")){
                var slot=el.getAsJsonObject();String type=slot.get("slot_type").getAsString();
                int index=counts.merge(type,1,Integer::sum)-1;
                if(!slot.has("costs")||!unlocked.contains(type+"_"+index))continue;
                unlockSum+=costs(slot.getAsJsonArray("costs"));
            }
        }
        if(gemSum>0)add(parts,"Gemstones",gemSum,7);
        if(unlockSum>0)add(parts,"Gemstone slot unlocks",unlockSum,7);
    }
    private static double costs(com.google.gson.JsonArray costs){
        double sum=0;
        for(var c:costs){var o=c.getAsJsonObject();String type=str(o,"type");
            if(type.equals("COINS"))sum+=o.get("coins").getAsDouble();
            else if(type.equals("ITEM"))sum+=price(str(o,"item_id"))*o.get("amount").getAsDouble();
            else if(type.equals("ESSENCE"))sum+=price("ESSENCE_"+str(o,"essence_type"))*o.get("amount").getAsDouble();}
        return sum;
    }
    private static void stars(List<Part> parts,CompoundTag tag,String raw,int cap){
        int level=Math.max(tag.getIntOr("upgrade_level",0),tag.getIntOr("dungeon_item_level",0));
        if(level<=0)return;
        var info=SkyData.info(raw);
        var upgrades=info!=null&&info.raw().has("upgrade_costs")?info.raw().getAsJsonArray("upgrade_costs"):null;
        int normal=upgrades==null?0:Math.min(level,upgrades.size());
        double essence=0;var materials=new LinkedHashMap<String,Double>();
        for(int i=0;i<normal;i++)for(var c:upgrades.get(i).getAsJsonArray()){
            var o=c.getAsJsonObject();String type=str(o,"type");double amount=o.has("amount")?o.get("amount").getAsDouble():0;
            if(type.equals("ESSENCE"))essence+=price("ESSENCE_"+str(o,"essence_type"))*amount;
            else if(type.equals("ITEM"))materials.merge(str(o,"item_id"),price(str(o,"item_id"))*amount,Double::sum);
            else if(type.equals("COINS"))materials.merge("SKYBLOCK_COIN",o.get("coins").getAsDouble(),Double::sum);
        }
        double master=0;
        if(upgrades!=null&&upgrades.size()==5)for(int i=5;i<Math.min(level,10);i++)master+=price(MASTER[i-5]);
        double mat=0;for(double v:materials.values())mat+=v;
        if(essence+mat>0)add(parts,"Stars ("+normal+")",essence+mat,8);
        if(!materials.isEmpty()){
            var sorted=new ArrayList<>(materials.entrySet());sorted.sort((a,b)->Double.compare(b.getValue(),a.getValue()));
            for(int i=0;i<Math.min(cap,sorted.size());i++)parts.add(new Part("  "+SkyData.displayName(sorted.get(i).getKey()),sorted.get(i).getValue(),-1));
        }
        if(master>0)add(parts,"Master stars ("+Math.min(5,level-5)+")",master,8);
    }
    private static String str(JsonObject o,String k){return o.has(k)?o.get(k).getAsString():"";}
}
