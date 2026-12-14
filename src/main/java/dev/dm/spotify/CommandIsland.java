package dev.dm.spotify;

import java.util.*;

/** Server island IDs. Empty selection means unrestricted; unrecognized saved IDs never mean Any. */
enum CommandIsland {
    PRIVATE_ISLAND("dynamic","Private Island"),HUB("hub","Hub"),DUNGEON_HUB("dungeon_hub","Dungeon Hub"),
    THE_BARN("farming_1","The Barn"),THE_PARK("foraging_1","The Park"),GOLD_MINES("mining_1","Gold Mine"),
    DEEP_CAVERNS("mining_2","Deep Caverns"),DWARVEN_MINES("mining_3","Dwarven Mines / Base Camp"),
    CRYSTAL_HOLLOWS("crystal_hollows","Crystal Hollows"),MINESHAFT("mineshaft","Mineshaft"),
    SPIDERS_DEN("combat_1","Spider's Den"),THE_END("combat_3","The End"),CRIMSON_ISLE("crimson_isle","Crimson Isle"),
    GARDEN("garden","Garden"),BACKWATER_BAYOU("fishing_1","Backwater Bayou"),LOTUS_ATOLL("lotus_atoll","Lotus Atoll"),
    GALATEA("foraging_2","Galatea"),TORRHUS_CANYON("foraging_3","Torrhus Canyon"),SAFARI("safari","Safari"),
    THE_RIFT("rift","The Rift"),DARK_AUCTION("dark_auction","Dark Auction"),THE_CATACOMBS("dungeon","The Catacombs"),
    KUUDRA("kuudra","Kuudra"),JERRYS_WORKSHOP("winter","Jerry's Workshop");
    final String id,title;
    CommandIsland(String id,String title){this.id=id;this.title=title;}
    static CommandIsland find(String value){
        if(value==null)return null;
        value=value.strip();
        for(var island:values())if(island.id.equalsIgnoreCase(value)||island.name().equalsIgnoreCase(value)||island.title.equalsIgnoreCase(value))return island;
        return switch(value.toUpperCase(Locale.ROOT)){case "END"->THE_END;case "DUNGEON","CATACOMBS"->THE_CATACOMBS;case "DWARVEN_MINES"->DWARVEN_MINES;case "JERRY_WORKSHOP","WINTER"->JERRYS_WORKSHOP;case "SPIDER_DEN"->SPIDERS_DEN;default->null;};
    }
    static Set<String> normalized(Set<String> input){
        if(input==null||input.isEmpty())return Set.of();var result=new LinkedHashSet<String>();
        for(String s:input){var island=find(s);result.add(island==null?(s==null||s.isBlank()?"unknown":s.strip().toLowerCase(Locale.ROOT).substring(0,Math.min(s.strip().length(),80))):island.id);if(result.size()>=64)break;}
        return Collections.unmodifiableSet(result);
    }
    static boolean overlap(Set<String> a,Set<String> b){return a.isEmpty()||b.isEmpty()||a.stream().anyMatch(b::contains);}
    static String summary(Set<String> selection){
        if(selection.isEmpty())return "Any island";
        var labels=new ArrayList<String>();for(var i:values())if(selection.contains(i.id))labels.add(i.title);
        long unknown=selection.stream().filter(id->find(id)==null).count();if(unknown>0)labels.add(unknown+" unknown island"+(unknown==1?"":"s"));
        return String.join(", ",labels);
    }
    static String area(List<String> lines){
        for(String text:lines){String s=SlayerData.clean(text);if(s.matches("The Catacombs \\([FM][1-7]\\)"))return THE_CATACOMBS.id;
            s=s.replaceFirst("^[⏣ф]\\s*","");
            switch(s){
                case "Void Sepulture","The End","Dragon's Nest","Zealot Bruiser Hideout"->{return THE_END.id;}
                case "Dwarven Base Camp","Dwarven Mines","Dwarven Village","Glacite Tunnels","Dwarven Tavern","The Forge"->{return DWARVEN_MINES.id;}
                case "Crystal Nucleus","Mithril Deposits","Jungle","Goblin Holdout","Precursor Remnants","Magma Fields"->{return CRYSTAL_HOLLOWS.id;}
                case "Dungeon Hub"->{return DUNGEON_HUB.id;}
                case "Village","Crypts","Hub Crypts","Bazaar Alley","Auction House"->{return HUB.id;}
                case "Spider's Den","Arachne's Sanctuary","Arachne's Burrow"->{return SPIDERS_DEN.id;}
                case "Smoldering Tomb","Crimson Isle","Stronghold","Scarlet Fields"->{return CRIMSON_ISLE.id;}
                case "Private Island","Your Island"->{return PRIVATE_ISLAND.id;}
                case "Garden","The Garden"->{return GARDEN.id;}
                case "Backwater Bayou"->{return BACKWATER_BAYOU.id;}
                case "Lotus Atoll"->{return LOTUS_ATOLL.id;}
                case "Mineshaft"->{return MINESHAFT.id;}
            }
        }return "";
    }
}
