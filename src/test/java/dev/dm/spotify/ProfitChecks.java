package dev.dm.spotify;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import java.nio.file.*;
import java.util.*;

/** Profit trackers, price lookups, SkyHanni import and item value, all from fixed fixtures. */
final class ProfitChecks {
    private static int checks;
    private static void check(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    private static boolean near(double a,double b){return Math.abs(a-b)<1e-6*Math.max(1,Math.abs(b));}

    static final String ITEMS="""
        {"items":[
         {"id":"NULL_SPHERE","name":"Null Sphere","tier":"UNCOMMON","material":"FIREWORK_STAR","npc_sell_price":2000},
         {"id":"JUDGEMENT_CORE","name":"Judgement Core","tier":"LEGENDARY","material":"SKULL_ITEM","skin":{"value":"abc","signature":"sig"}},
         {"id":"SUMMONING_EYE","name":"Summoning Eye","tier":"EPIC","material":"SKULL_ITEM"},
         {"id":"BOBBIN_SCRIPTURES","name":"Bobbin' Scriptures","tier":"EPIC","material":"BOOK"},
         {"id":"GLACITE_JEWEL","name":"Glacite Jewel","tier":"RARE","material":"SKULL_ITEM"},
         {"id":"OPAL_CRYSTAL","name":"Opal Crystal","tier":"EPIC","material":"SKULL_ITEM"},
         {"id":"TUNGSTEN_KEY","name":"Tungsten Key","tier":"RARE","material":"SKULL_ITEM"},
         {"id":"SUSPICIOUS_SCRAP","name":"Suspicious Scrap","tier":"RARE","material":"SKULL_ITEM"},
         {"id":"CLAW_FOSSIL","name":"Claw Fossil","tier":"EPIC","material":"SKULL_ITEM"},
         {"id":"ENCHANTED_ENDSTONE","name":"Enchanted End Stone","tier":"UNCOMMON","material":"END_STONE","npc_sell_price":320},
         {"id":"HYPERION","name":"Hyperion","tier":"LEGENDARY","material":"IRON_SWORD",
          "upgrade_costs":[[{"type":"ESSENCE","essence_type":"WITHER","amount":150}],[{"type":"ESSENCE","essence_type":"WITHER","amount":300}],
                           [{"type":"ESSENCE","essence_type":"WITHER","amount":500}],[{"type":"ESSENCE","essence_type":"WITHER","amount":900}],
                           [{"type":"ESSENCE","essence_type":"WITHER","amount":1500}]],
          "gemstone_slots":[{"slot_type":"SAPPHIRE","costs":[{"type":"COINS","coins":250000},{"type":"ITEM","item_id":"FLAWLESS_SAPPHIRE_GEM","amount":4}]},
                            {"slot_type":"COMBAT","costs":[{"type":"COINS","coins":250000}]}]},
         {"id":"SMOLDERING","name":"Smoldering Chunk","tier":"COMMON","material":"STONE"},
         {"id":"WITHER_BLOOD","name":"Wither Blood","tier":"EPIC","material":"SKULL_ITEM"}
        ]}""";
    static final String SLAYER="{\"slayers\":{\"Voidgloom Seraph\":[\"NULL_SPHERE\",\"JUDGEMENT_CORE\",\"SUMMONING_EYE\"]}}";
    static final String FISHING="{\"categories\":{\"General\":[\"BOBBIN_SCRIPTURES\"]}}";
    static final String REFORGES="{\"WITHER_BLOOD\":{\"internalName\":\"WITHER_BLOOD\",\"reforgeName\":\"Withered\"}}";
    static final String BAZAAR="""
        {"products":{
         "NULL_SPHERE":{"quick_status":{"buyPrice":1000,"sellPrice":900}},
         "SUMMONING_EYE":{"quick_status":{"buyPrice":1500000,"sellPrice":1400000}},
         "ENCHANTMENT_ULTIMATE_WISE_5":{"quick_status":{"buyPrice":200000,"sellPrice":150000}},
         "ENCHANTMENT_SHARPNESS_6":{"quick_status":{"buyPrice":50000,"sellPrice":40000}},
         "ENCHANTMENT_ICE_COLD_1":{"quick_status":{"buyPrice":10000000,"sellPrice":9000000}},
         "ESSENCE_WITHER":{"quick_status":{"buyPrice":4000,"sellPrice":3000}},
         "HOT_POTATO_BOOK":{"quick_status":{"buyPrice":80000,"sellPrice":70000}},
         "FUMING_POTATO_BOOK":{"quick_status":{"buyPrice":1200000,"sellPrice":1100000}},
         "RECOMBOBULATOR_3000":{"quick_status":{"buyPrice":7000000,"sellPrice":6500000}},
         "FLAWLESS_SAPPHIRE_GEM":{"quick_status":{"buyPrice":3000000,"sellPrice":2800000}},
         "PERFECT_SAPPHIRE_GEM":{"quick_status":{"buyPrice":15000000,"sellPrice":14000000}},
         "TUNGSTEN_KEY":{"quick_status":{"buyPrice":200000,"sellPrice":180000}},
         "SUSPICIOUS_SCRAP":{"quick_status":{"buyPrice":50000,"sellPrice":45000}},
         "GLACITE_JEWEL":{"quick_status":{"buyPrice":300000,"sellPrice":250000}},
         "ENCHANTED_ENDSTONE":{"quick_status":{"buyPrice":0,"sellPrice":0}},
         "FIRST_MASTER_STAR":{"quick_status":{"buyPrice":10000000,"sellPrice":9000000}},
         "SECOND_MASTER_STAR":{"quick_status":{"buyPrice":20000000,"sellPrice":19000000}},
         "RAW_FISH:2":{"quick_status":{"buyPrice":30,"sellPrice":20}},
         "ENCHANTMENT_SMOLDERING_1":{"quick_status":{"buyPrice":900000,"sellPrice":800000}}
        }}""";
    static final String BIN="{\"JUDGEMENT_CORE\":80000000,\"HYPERION\":900000000,\"BOBBIN_SCRIPTURES\":2500000,\"OPAL_CRYSTAL\":1000000,\"CLAW_FOSSIL\":30000000,\"WITHER_BLOOD\":400000,\"ENDERMAN;4\":50000000}";

    static void install(){
        SkyData.install(new SkyData.Prices(SkyData.parseBazaar(BAZAAR),SkyData.parseBin(BIN),7),SkyData.build(ITEMS,SLAYER,FISHING,REFORGES));
    }

    static int run(){
        checks=0;
        // ---- text helpers ----
        check(SkyText.parse("1,234")==1234&&SkyText.parse("1.5k")==1500&&SkyText.parse("2m")==2_000_000,"number parsing");
        check(SkyText.parse("abc")==-1,"bad numbers rejected");
        check(SkyText.amount("§9Glacite Jewel §8x2").equals(new SkyText.Amount("Glacite Jewel",2)),"trailing amount");
        check(SkyText.amount("8x Enchanted Pork").equals(new SkyText.Amount("Enchanted Pork",8)),"leading amount");
        check(SkyText.amount("+3,000 Glacite Powder").equals(new SkyText.Amount("Glacite Powder",3000)),"plus amount");
        check(SkyText.amount("Opal Crystal").equals(new SkyText.Amount("Opal Crystal",1)),"single item");
        check(SkyText.roman("IV")==4&&SkyText.roman("XIV")==14&&SkyText.toRoman(9).equals("IX"),"roman numerals");
        check(SkyText.coins(999).equals("999")&&SkyText.coins(1500).equals("1.5k")&&SkyText.coins(12_340_000).equals("12.3M")&&SkyText.coins(1_050_000_000).equals("1.05B"),"short coins");
        check(SkyText.coins(-131_841_437).equals("-132M"),"negative coins");

        // ---- prices and names ----
        install();
        check(SkyData.items().byId().size()==13,"items parsed");
        check(near(SkyData.trackerPrice("NULL_SPHERE",SkyData.Source.INSTANT_BUY),2000),"NPC price is the floor");
        check(near(SkyData.trackerPrice("SUMMONING_EYE",SkyData.Source.INSTANT_BUY),1_500_000),"instant buy side");
        check(near(SkyData.trackerPrice("SUMMONING_EYE",SkyData.Source.INSTANT_SELL),1_400_000),"instant sell side");
        check(near(SkyData.trackerPrice("JUDGEMENT_CORE",SkyData.Source.INSTANT_BUY),80_000_000),"lowest BIN fallback");
        check(near(SkyData.trackerPrice("ENDERMAN;4",SkyData.Source.INSTANT_BUY),50_000_000),"pet BIN key");
        check(near(SkyData.trackerPrice("SKYBLOCK_COIN",SkyData.Source.INSTANT_BUY),1),"coins worth one");
        check(near(SkyData.trackerPrice("ENCHANTED_ENDSTONE",SkyData.Source.INSTANT_BUY),320),"empty bazaar falls back to NPC");
        check(SkyData.bazaarKey("ULTIMATE_WISE;5").equals("ENCHANTMENT_ULTIMATE_WISE_5"),"enchant bazaar key");
        check(SkyData.bazaarKey("ENDERMAN;4").equals("ENDERMAN;4"),"pet key unchanged");
        check(SkyData.bazaarKey("SMOLDERING;1").equals("ENCHANTMENT_SMOLDERING_1"),"enchant named like an item");
        check(SkyData.displayName("SMOLDERING;1").equals("§9Smoldering I"),"enchant named like an item displays as a book");
        check(near(SkyData.trackerPrice("RAW_FISH-2",SkyData.Source.INSTANT_BUY),30),"NEU damage ids priced from the bazaar");
        check(near(SkyData.trackerPrice("ICE_COLD;1",SkyData.Source.INSTANT_BUY),10_000_000),"enchant book price");
        check("NULL_SPHERE".equals(SkyData.idForName("§aNull Sphere")),"name to id");
        check("BOBBIN_SCRIPTURES".equals(SkyData.idForName("Bobbin' Scriptures")),"apostrophe names");
        check("ICE_COLD;1".equals(SkyData.idForName("Enchanted Book (Ice Cold I)")),"enchanted book names");
        check("ICE_COLD;1".equals(SkyData.idForName("Ice Cold I")),"bare enchant names");
        check("ESSENCE_WITHER".equals(SkyData.idForName("Wither Essence")),"essence names");
        check("SKYBLOCK_COIN".equals(SkyData.idForName("Coins")),"coins name");
        check(SkyData.idForName("Glacite Powder")==null,"powder is not an item");
        check(SkyData.displayName("JUDGEMENT_CORE").equals("§6Judgement Core"),"rarity colour");
        check(SkyData.displayName("ICE_COLD;1").equals("§9Ice Cold I"),"enchant display");
        check(SkyData.displayName("ENDERMAN;4").equals("§6Enderman"),"pet display");
        check("Withered".equalsIgnoreCase(SkyData.items().reforgeStones().keySet().iterator().next()),"reforge stones");

        // ---- item identity ----
        var pet=new CompoundTag();pet.putString("id","PET");pet.putString("petInfo","{\"type\":\"ENDERMAN\",\"tier\":\"LEGENDARY\"}");
        check(SkyItems.trackerId(pet).equals("ENDERMAN;4"),"pet tracker id");
        var book=new CompoundTag();book.putString("id","ENCHANTED_BOOK");var be=new CompoundTag();be.putInt("ultimate_wise",5);book.put("enchantments",be);
        check(SkyItems.trackerId(book).equals("ULTIMATE_WISE;5"),"book tracker id");
        var legacy=new CompoundTag();var extra=new CompoundTag();extra.putString("id","NULL_SPHERE");legacy.put("ExtraAttributes",extra);
        check(SkyItems.baseId(legacy.contains("id")?legacy:legacy.getCompoundOrEmpty("ExtraAttributes")).equals("NULL_SPHERE"),"legacy wrapper");

        // ---- sacks ----
        var sack=ItemGainFeed.sackChanges("Added items:\n  +64 Null Sphere (Combat Sack)\n  +2 Summoning Eye (Combat Sack)\n  -5 Null Sphere (Combat Sack)\nThis message can be disabled");
        check(sack.size()==2&&sack.get(0).equals(Map.entry("NULL_SPHERE",64L))&&sack.get(1).equals(Map.entry("SUMMONING_EYE",2L)),"sack hover parsing keeps gains only");
        check(ItemGainFeed.SACK_MOVE.matcher("Moved 64 Null Sphere from your Sacks to your inventory.").matches(),"sack withdraw recognised");

        // ---- engine ----
        var t=new SlayerProfit();
        t.setContext(SlayerData.Kind.ENDERMAN,4,true,true);
        t.gain(new ItemGainFeed.Gain("NULL_SPHERE",10,ItemGainFeed.Source.SACKS,null));
        t.gain(new ItemGainFeed.Gain("SUMMONING_EYE",1,ItemGainFeed.Source.INVENTORY,null));
        t.gain(new ItemGainFeed.Gain("ENCHANTED_ENDSTONE",64,ItemGainFeed.Source.INVENTORY,null));
        t.chat("  SLAYER QUEST COMPLETE!");
        t.chat("Took 2.4k coins from your bank for auto-slayer...");
        var d=t.view(false);
        check(d.items.get("NULL_SPHERE").totalAmount==10&&d.items.get("SUMMONING_EYE").timesGained==1,"slayer drops recorded");
        check(!d.items.containsKey("ENCHANTED_ENDSTONE"),"items off the slayer list ignored");
        check(d.counter("kills")==1&&d.counter("spawnCost")==2400,"kills and auto-slayer cost");
        check(near(t.profit(d),10*2000+1_500_000-2400),"slayer profit");
        check(t.view(true).counter("kills")==1,"session mirrors totals");
        t.toggleHidden("SUMMONING_EYE");check(near(t.itemValue(t.view(false)),20_000),"hidden items excluded");
        t.toggleHidden("SUMMONING_EYE");
        t.resetSession();check(t.view(true).items.isEmpty()&&t.view(false).counter("kills")==1,"session reset keeps totals");
        t.setContext(SlayerData.Kind.ENDERMAN,4,true,false);
        t.gain(new ItemGainFeed.Gain("NULL_SPHERE",5,ItemGainFeed.Source.SACKS,null));
        check(t.view(false).items.get("NULL_SPHERE").totalAmount==10,"outside slayer area ignored");
        var s=new ProfitTrackers.Settings();
        check(SlayerProfit.correctArea(SlayerData.Kind.ENDERMAN,"combat_3","Void Sepulture",s),"voidgloom area");
        check(SlayerProfit.correctArea(SlayerData.Kind.ENDERMAN,"combat_3","",s),"voidgloom no-area option");
        check(!SlayerProfit.correctArea(SlayerData.Kind.ENDERMAN,"combat_3","Dragon's Nest",s),"nest off by default");
        check(SlayerProfit.correctArea(SlayerData.Kind.ZOMBIE,"hub","Graveyard",s)&&!SlayerProfit.correctArea(SlayerData.Kind.ZOMBIE,"dynamic","Graveyard",s),"graveyard only on hub");
        check(SlayerProfit.correctArea(SlayerData.Kind.BLAZE,"crimson_isle","Scarlet Fields",s)&&!SlayerProfit.correctArea(SlayerData.Kind.BLAZE,"hub","Village",s),"inferno anywhere on Crimson Isle");
        check(SlayerProfit.correctArea(SlayerData.Kind.ZOMBIE,"hub","Coal Mine",s)&&SlayerProfit.correctArea(SlayerData.Kind.ZOMBIE,"","Graveyard",s),"revenant hub areas and fallback");
        check(SlayerProfit.correctArea(SlayerData.Kind.SPIDER,"combat_1","Gravel Mines",s)&&SlayerProfit.correctArea(SlayerData.Kind.SPIDER,"crimson_isle","Burning Desert",s)&&!SlayerProfit.correctArea(SlayerData.Kind.SPIDER,"hub","Village",s),"tarantula areas");
        check(SlayerProfit.correctArea(SlayerData.Kind.WOLF,"foraging_1","Birch Park",s)&&SlayerProfit.correctArea(SlayerData.Kind.WOLF,"hub","Ruins",s)&&!SlayerProfit.correctArea(SlayerData.Kind.WOLF,"hub","Village",s),"sven areas");
        check(SlayerProfit.correctArea(SlayerData.Kind.VAMPIRE,"rift","Stillgore Château",s)&&SlayerProfit.correctArea(SlayerData.Kind.VAMPIRE,"rift","Wyld Woods",s)&&!SlayerProfit.correctArea(SlayerData.Kind.VAMPIRE,"hub","Village",s),"riftstalker areas");
        check(SlayerProfit.PURSE.matcher("Purse: 12,345,678 (+5)").find()&&SlayerProfit.PURSE.matcher("Piggy: 100").find(),"purse line");
        var lines=List.of("SKYBLOCK","⏣ Void Sepulture","Purse: 1");
        check(ProfitTracker.area(lines).equals("Void Sepulture"),"area line");

        // ---- fishing ----
        var fc=FishingProfit.COINS.matcher(" GOOD CATCH! You caught 12,500 Coins!");
        check(fc.matches()&&fc.group(1).equals("12,500"),"fishing coins");

        // ---- corpse ----
        var c=new CorpseProfit();
        for(String l:List.of("▬".repeat(64),"  TUNGSTEN CORPSE LOOT! ","","  REWARDS","    Glacite Powder x3,000","    Glacite Jewel x2","    Opal Crystal","    Enchanted Book (Ice Cold I)","▬".repeat(64),"    Opal Crystal"))c.handle(l);
        c.handle("LUCKY! Your Resourceful perk saved your key from being consumed!");
        var cd=c.view(false);
        check(cd.counter("looted:TUNGSTEN")==1&&cd.counter("saved:TUNGSTEN")==1,"corpse counted and key saved");
        check(cd.items.get("GLACITE_JEWEL").totalAmount==2&&cd.items.get("OPAL_CRYSTAL").totalAmount==1&&cd.items.get("ICE_COLD;1").totalAmount==1,"corpse loot lines");
        check(!cd.items.containsKey("GLACITE_POWDER"),"powder skipped");
        check(near(c.costs(cd),0),"saved key costs nothing");
        c.handle("  TUNGSTEN CORPSE LOOT!");c.handle("▬".repeat(64));
        check(near(c.costs(c.view(false)),200_000),"used key costs its price");
        check(!c.alerts(),"corpse loot never alerts");

        // ---- excavator ----
        var x=new ExcavatorProfit();
        for(String l:List.of("▬".repeat(64),"  EXCAVATION COMPLETE ","","  REWARDS","    Glacite Powder x1,500","    Fossil Dust x250","    Claw Fossil","▬".repeat(64)))x.handle(l);
        x.handle("You didn't find anything. Maybe next time!");
        var xd=x.view(false);
        check(xd.counter("excavations")==2&&xd.counter("glacitePowder")==1500&&xd.counter("fossilDust")==250,"excavator counters");
        check(xd.items.get("CLAW_FOSSIL").totalAmount==1,"fossil recorded");
        check(near(x.costs(xd),100_000),"scrap cost per excavation");
        check(near(x.itemValue(xd),30_000_000+250*50_000/500.0),"dust valued at scrap/500");

        // ---- big-drop alert ----
        check(BigDropAlert.qualifies(5_000_000,5_000_000)&&!BigDropAlert.qualifies(4_999_999,5_000_000)&&!BigDropAlert.qualifies(1e9,0),"alert threshold");
        check(BigDropAlert.chatText("JUDGEMENT_CORE",1,80_000_000).equals("§a+Tracker Drop§7: §6Judgement Core §7(§680M§7)"),"alert text");
        check(BigDropAlert.chatText("NULL_SPHERE",64,128_000).startsWith("§a+Tracker Drop§7: §764x §aNull Sphere"),"alert amount");
        var gate=new RareDropGate();check(gate.accept("A#1",0)&&!gate.accept("A#1",1000),"one alert per pickup");

        // ---- SkyHanni import ----
        try{
            var dir=Files.createTempDirectory("dm-import");var file=dir.resolve("config.json");
            Files.writeString(file,"""
                {"storage":{"players":{"aa4d":{"profiles":{"lime":{
                 "slayerProfitData":{
                  "Voidgloom Seraph IV":{"slayerSpawnCost":-131841437,"slayerCompletedCount":3373,"items":{"NULL_SPHERE":{"timesGained":3000,"totalAmount":398708,"hidden":false}},"sessionUptime":[[{"type":"normal","session":"NORMAL"},"220297702"]]},
                  "":{"slayerSpawnCost":0,"slayerCompletedCount":0,"items":{}}},
                 "fishing":{"fishingProfitTracker":{"totalCatchAmount":79277,"items":{"BOBBIN_SCRIPTURES":{"timesGained":2,"totalAmount":2,"hidden":true}}}},
                 "mining":{"mineshaft":{"corpseProfitTracker":{"corpsesLooted":{"LAPIS":303,"TUNGSTEN":44},"keysSaved":{"TUNGSTEN":3},"bucketedItems":{"TUNGSTEN":{"OPAL_CRYSTAL":{"timesGained":5,"totalAmount":5}}},"items":{}}},
                  "fossilExcavatorProfitTracker":{"timesExcavated":1166,"glacitePowderGained":1828704,"fossilDustGained":0,"items":{"CLAW_FOSSIL":{"timesGained":3,"totalAmount":3}}}}}}}}}}
                """);
            var found=SkyHanniImport.scan(file);
            check(found.size()==1&&found.get(0).name().equals("lime"),"import finds the profile");
            var r=SkyHanniImport.read(found.get(0));
            var v=r.get("slayer").get("Voidgloom Seraph IV");
            check(v.counter("kills")==3373&&v.counter("spawnCost")==131_841_437L&&v.items.get("NULL_SPHERE").totalAmount==398_708,"slayer import totals");
            check(v.uptimeMs==220_297_702L&&!r.get("slayer").containsKey(""),"slayer uptime and blank key skipped");
            check(r.get("fishing").get("").counter("catches")==79_277&&r.get("fishing").get("").items.get("BOBBIN_SCRIPTURES").hidden,"fishing import");
            check(r.get("corpse").get("TUNGSTEN").counter("looted:TUNGSTEN")==44&&r.get("corpse").get("TUNGSTEN").counter("saved:TUNGSTEN")==3&&r.get("corpse").get("LAPIS").counter("looted:LAPIS")==303,"corpse import");
            check(r.get("corpse").get("TUNGSTEN").items.get("OPAL_CRYSTAL").totalAmount==5,"bucketed corpse items");
            check(r.get("excavator").get("").counter("excavations")==1166&&r.get("excavator").get("").counter("glacitePowder")==1_828_704,"excavator import");
            check(found.get(0).summary().contains("3,373 slayer bosses")&&found.get(0).summary().contains("1,166 excavations"),"import preview");
            check(SkyHanniImport.scan(dir.resolve("missing.json")).isEmpty(),"missing file is empty");
            Files.delete(file);Files.delete(dir);
        }catch(java.io.IOException e){throw new AssertionError(e);}

        // ---- item value ----
        var hype=new CompoundTag();
        hype.putString("id","HYPERION");hype.putInt("rarity_upgrades",1);hype.putInt("hot_potato_count",15);hype.putInt("upgrade_level",7);
        hype.putString("modifier","withered");
        var ench=new CompoundTag();ench.putInt("ultimate_wise",5);ench.putInt("sharpness",6);ench.putInt("unknown_thing",3);hype.put("enchantments",ench);
        var gems=new CompoundTag();gems.putString("SAPPHIRE_0","PERFECT");var gc=new CompoundTag();gc.putString("quality","FLAWLESS");gems.put("COMBAT_0",gc);gems.putString("COMBAT_0_gem","SAPPHIRE");
        var unlocked=new ListTag();unlocked.add(StringTag.valueOf("SAPPHIRE_0"));unlocked.add(StringTag.valueOf("COMBAT_0"));gems.put("unlocked_slots",unlocked);
        hype.put("gems",gems);
        var r=ItemValue.of(hype);
        double sell=ProfitTrackers.settings().valueSource==SkyData.Source.INSTANT_SELL?1:0;
        check(sell==1,"value uses instant sell by default");
        double expected=900_000_000                         // base (BIN)
            +6_500_000                                       // recomb
            +10*70_000+5*1_100_000                           // potato books
            +150_000+40_000                                  // enchantments
            +400_000                                         // reforge stone
            +14_000_000+2_800_000                            // gems
            +250_000+4*2_800_000+250_000                     // slot unlocks
            +(150+300+500+900+1500)*3000                     // stars
            +9_000_000+19_000_000;                           // master stars
        check(near(r.total(),expected),"item value total "+r.total()+" vs "+expected);
        check(r.parts().stream().anyMatch(p->p.label().contains("Ultimate Wise V")),"enchant breakdown");
        check(r.parts().stream().anyMatch(p->p.label().startsWith("Master stars (2)")),"master stars");
        var plain=new CompoundTag();plain.putString("id","NULL_SPHERE");
        check(near(ItemValue.of(plain).total(),2000)&&ItemValue.of(plain).parts().isEmpty(),"plain item is its price");
        check(ItemValue.of(new CompoundTag())==null,"non-SkyBlock items have no value");

        // ---- recipes and craft cost ----
        var hr=CraftCost.parse("{\"recipe\":{\"A1\":\"WITHER_BLOOD:1\",\"A2\":\"WITHER_BLOOD:1\",\"B2\":\"NULL_SPHERE:8\",\"C3\":\"\"}}");
        check(hr.size()==1&&hr.get(0).count()==1&&hr.get(0).inputs().equals(List.of(new CraftCost.Input("WITHER_BLOOD",2),new CraftCost.Input("NULL_SPHERE",8))),"grid recipe merges inputs");
        var multi=CraftCost.parse("{\"recipes\":[{\"type\":\"crafting\",\"A2\":\"RAW_FISH-2:32\",\"count\":4},{\"type\":\"forge\",\"inputs\":[\"SKYBLOCK_COIN:50000000\",\"WITHER_BLOOD:1\"],\"count\":1},{\"type\":\"npc_shop\",\"cost\":[]}]}");
        check(multi.size()==2&&multi.get(0).count()==4&&multi.get(0).inputs().get(0).id().equals("RAW_FISH:2"),"recipe list, damage ids and count");
        check(multi.get(1).inputs().get(0).equals(new CraftCost.Input("SKYBLOCK_COIN",50_000_000)),"forge inputs with coins");
        check(CraftCost.parse("{\"crafttext\":\"\"}").isEmpty()&&CraftCost.parse("").isEmpty(),"no recipe");
        CraftCost.install("HYPERION",hr);
        var cc=CraftCost.of("HYPERION");
        check(cc!=null&&near(cc.total(),2*400_000+8*900),"craft cost uses instant sell, NPC floor ignored for materials "+(cc==null?0:cc.total()));
        check(cc.lines().get(0).id().equals("WITHER_BLOOD"),"craft lines sorted by cost");
        CraftCost.install("CLAW_FOSSIL",List.of(new CraftCost.Recipe(List.of(new CraftCost.Input("UNPRICED_THING",1)),1)));
        CraftCost.install("UNPRICED_THING",List.of());
        check(CraftCost.of("CLAW_FOSSIL")==null,"incomplete recipes are skipped");
        CraftCost.install("SUMMONING_EYE",List.of(new CraftCost.Recipe(List.of(new CraftCost.Input("HYPERION",1)),2)));
        check(near(CraftCost.of("SUMMONING_EYE").total(),900_000_000/2.0),"market price preferred over sub-recipe, output count divides");

        // ---- tooltip strip ----
        check(ItemValueTooltip.spread(2_310_000,2_050_000).equals("§c-11%")&&ItemValueTooltip.spread(100,107).equals("§a+7%")&&ItemValueTooltip.spread(0,5).isEmpty(),"spread");
        var eye=new CompoundTag();eye.putString("id","SUMMONING_EYE");
        var eyeLines=ItemValueTooltip.build(eye,2);
        String eyeStrip=eyeLines[0].get(0).getString();
        check(eyeStrip.startsWith("§b◆ DM §7buy §61.5M")&&eyeStrip.contains("§7sell §61.4M")&&eyeStrip.contains("spread §c-7%"),"bazaar strip "+eyeStrip);
        check(eyeLines[0].get(1).getString().contains("×2 → §62.8M"),"stack total uses value source");
        var hyLines=ItemValueTooltip.build(hype,1);
        String hyStrip=hyLines[0].get(0).getString();
        check(hyStrip.startsWith("§b◆ DM §6"+SkyText.coins(expected))&&hyStrip.contains("§7craft §e"+SkyText.coins(cc.total()+expected-900_000_000))&&hyStrip.endsWith("§8⇧"),"upgraded item strip "+hyStrip);
        var tree=hyLines[1].stream().map(line->line.getString()).toList();
        check(tree.stream().anyMatch(l->l.contains("├ §7base §6900M")),"tree base");
        check(tree.stream().anyMatch(l->l.contains("└ §7craft materials")),"craft is the last branch");
        check(tree.stream().anyMatch(l->l.contains("Wither Blood ×2")),"craft materials listed");
        check(tree.stream().anyMatch(l->l.contains("│  §8Ultimate Wise V")),"enchant children under their branch");

        var panel=hyLines[2].stream().map(line->line.getString()).toList();
        check(panel.contains("§e§lCraft-up cost")&&panel.contains("§e§lValue breakdown"),"panel sections");
        check(panel.stream().anyMatch(l->l.startsWith("§7 Wither Blood §8×2\t§6"))&&panel.stream().anyMatch(l->l.startsWith("§7 Null Sphere §8×8\t")),"panel lists every material with its cost");
        check(panel.stream().anyMatch(l->l.equals("§7 materials\t§e"+SkyText.coins(cc.total())))&&panel.stream().anyMatch(l->l.startsWith("§f = craft total\t§e"+SkyText.coins(cc.total()+expected-900_000_000))),"panel adds materials and upgrades");
        check(panel.stream().anyMatch(l->l.equals("§f = total\t§6"+SkyText.coins(expected))),"panel value total");
        check(eyeLines[2].isEmpty()&&eyeLines[1].equals(eyeLines[0])&&!eyeStrip.contains("⇧")&&!eyeStrip.contains("craft"),"plain bazaar items: price line only, no breakdown or panel");

        // ---- last sold fallback ----
        long now=java.time.Instant.parse("2026-12-19T08:00:00Z").toEpochMilli();
        var sale=LastSold.parseAuction("[{\"min\":5,\"max\":9,\"avg\":7.0,\"volume\":2,\"time\":\"2026-12-18T06:00:00\"},{\"min\":1,\"max\":1,\"avg\":99.0,\"volume\":0,\"time\":\"2026-12-19T07:00:00\"},{\"min\":8,\"max\":8,\"avg\":8.0,\"volume\":1,\"time\":\"2026-12-18T09:00:00\"}]",now);
        check(sale.buy()==8&&sale.soldAt()==java.time.Instant.parse("2026-12-18T09:00:00Z").toEpochMilli(),"auction history: newest bucket with sales, in any order");
        check(LastSold.parseAuction("",now).soldAt()==0&&LastSold.parseAuction("[]",now).soldAt()==0&&LastSold.parseAuction(null,now)==null,"unknown, unsold and failed lookups");
        var bzSale=LastSold.parseBazaar("[{\"buy\":10,\"sell\":8,\"timestamp\":\"2026-12-18T00:00:00\"},{\"buy\":12,\"sell\":0,\"timestamp\":\"2026-12-18T05:00:00\"}]",now);
        check(bzSale.price(SkyData.Source.INSTANT_BUY)==12&&bzSale.price(SkyData.Source.INSTANT_SELL)==12,"bazaar history uses the newest record, other side when one is empty");
        check(LastSold.lookupable("ATTRIBUTE_SHARD")&&!LastSold.lookupable("PALEONTOLOGIST;1")&&!LastSold.lookupable("RAW_FISH:2"),"which ids are looked up");
        check(SkyData.marketPrice("UNLISTED_RELIC",SkyData.Source.INSTANT_SELL)==0,"unlisted and never sold is 0");
        LastSold.install("UNLISTED_RELIC",new LastSold.Sale(4_200_000,4_200_000,System.currentTimeMillis()-3*3600_000L,System.currentTimeMillis()));
        check(SkyData.marketPrice("UNLISTED_RELIC",SkyData.Source.INSTANT_SELL)==4_200_000&&SkyData.lastSoldAt("UNLISTED_RELIC")>0,"unlisted item uses its last sale");
        LastSold.install("SUMMONING_EYE",new LastSold.Sale(1,1,System.currentTimeMillis(),System.currentTimeMillis()));
        check(SkyData.marketPrice("SUMMONING_EYE",SkyData.Source.INSTANT_SELL)!=1&&SkyData.lastSoldAt("SUMMONING_EYE")==0,"live listings win over the last sale");
        LastSold.install("SUMMONING_EYE",null);
        var relic=new CompoundTag();relic.putString("id","UNLISTED_RELIC");
        var relicLines=ItemValueTooltip.build(relic,1);
        check(relicLines[0].get(0).getString().contains("§64.2M §8(sold 3h ago)")&&relicLines[2].stream().anyMatch(l->l.getString().equals("§7 none listed · last sold\t§83h ago")),"tooltip says the price is a last sale "+relicLines[0]);
        check(LastSold.age(5*60_000).equals("5m")&&LastSold.age(30*3600_000L).equals("30h")&&LastSold.age(5*86_400_000L).equals("5d"),"sale age format");
        LastSold.install("UNLISTED_RELIC",null);

        // ---- interactive tracker ----
        var it=new SlayerProfit();it.setContext(SlayerData.Kind.ENDERMAN,4,true,true);
        it.gain(new ItemGainFeed.Gain("NULL_SPHERE",10,ItemGainFeed.Source.SACKS,null));
        it.gain(new ItemGainFeed.Gain("SUMMONING_EYE",1,ItemGainFeed.Source.SACKS,null));
        it.chat("SLAYER QUEST COMPLETE!");
        var rowsI=it.build(it.view(true),true);
        check(rowsI.get(1).kind()==ProfitTracker.Kind.CONTROLS&&it.build(it.view(true),false).stream().noneMatch(row->row.kind()==ProfitTracker.Kind.CONTROLS),"controls only when interactive");
        java.util.function.ToIntFunction<String> w6=str->SkyText.clean(str).length()*6;
        check(ProfitTracker.control(20,w6)==0&&ProfitTracker.control(80,w6)==1&&ProfitTracker.control(140,w6)==-1,"control hit areas");
        var controlsRow=rowsI.get(1);
        check(it.click(controlsRow,80,false,w6)==null&&!it.hud.session,"all-time button");
        check(it.click(controlsRow,20,false,w6)==null&&it.hud.session,"session button");
        var eyeRow=rowsI.stream().filter(row->"SUMMONING_EYE".equals(row.item())).findFirst().orElseThrow();
        check("Summoning Eye x1 1.5M".equals(it.click(eyeRow,0,true,w6))&&!it.view(false).items.get("SUMMONING_EYE").hidden,"right-click copies only that item line");
        check(ProfitTracker.itemText("JUDGEMENT_CORE",11).equals("Judgement Core x11 880M")&&ProfitTracker.itemText("SKYBLOCK_COIN",1_234_567).equals("Coins 1.23M"),"line copy format");
        var sphereRow=rowsI.stream().filter(row->"NULL_SPHERE".equals(row.item())).findFirst().orElseThrow();
        check("§7(2k each)".equals(it.eachText(sphereRow))&&it.eachText(eyeRow)==null,"hovered item shows price each only when more than one");
        var killsRow=rowsI.stream().filter(row->row.kind()==ProfitTracker.Kind.COUNTER).findFirst().orElseThrow();
        check("Bosses killed: 1".equals(it.click(killsRow,0,true,w6))&&it.click(killsRow,0,false,w6)==null,"counter line copies its own text");
        var totalRow=rowsI.stream().filter(row->row.text().startsWith("§eTotal Profit")).findFirst().orElseThrow();
        check("Total Profit: +1.52M".equals(it.click(totalRow,0,true,w6)),"profit line copies its own text");
        check(it.click(rowsI.get(0),0,true,w6)==null,"heading copies nothing");
        var tip=it.tooltip(eyeRow);
        check(tip.contains("§eThis session")&&tip.contains("§eAll-time")&&tip.stream().anyMatch(l->l.contains("1x §7in §f1§7 drops"))&&tip.contains("§bRight-click to copy this line")&&tip.contains("§cClick to hide this item"),"item hover details");
        check(it.click(eyeRow,0,false,w6)==null&&it.view(false).items.get("SUMMONING_EYE").hidden,"click hides");
        check(it.build(it.view(true),true).stream().anyMatch(row->"SUMMONING_EYE".equals(row.item())&&row.text().contains("hidden"))&&it.build(it.view(true),false).stream().noneMatch(row->"SUMMONING_EYE".equals(row.item())),"hidden items stay clickable in the inventory view");
        check(it.click(eyeRow,0,false,w6)==null&&!it.view(false).items.get("SUMMONING_EYE").hidden,"click shows again");
        var profitRow=rowsI.stream().filter(row->row.kind()==ProfitTracker.Kind.PROFIT).findFirst().orElseThrow();
        var ptip=it.tooltip(profitRow);
        check(ptip.indexOf("§eThis session")<ptip.indexOf("§eAll-time")&&ptip.stream().anyMatch(l->l.contains("Bosses killed")),"profit hover compares session and all-time");

        // ---- enchanted books ----
        var mixed=new CompoundTag();mixed.putString("id","ENCHANTED_BOOK");var me=new CompoundTag();me.putInt("ultimate_wise",5);me.putInt("sharpness",6);mixed.put("enchantments",me);
        check(near(ItemValue.of(mixed).total(),150_000+40_000),"mixed book is the sum of its enchants");
        var single=new CompoundTag();single.putString("id","ENCHANTED_BOOK");var se=new CompoundTag();se.putInt("ultimate_wise",5);single.put("enchantments",se);
        check(near(ItemValue.of(single).total(),150_000)&&ItemValue.of(single).parts().isEmpty(),"single book priced whole");
        String bookStrip=ItemValueTooltip.build(single,1)[0].get(0).getString();
        check(bookStrip.contains("§7buy §6200k")&&bookStrip.contains("§7sell §6150k")&&bookStrip.contains("spread §c-25%"),"book shows bazaar buy/sell "+bookStrip);

        // ---- tooltip scrolling ----
        TooltipScroll.test=true;TooltipScroll.reset();TooltipScroll.settingsForTests(100,3,3);
        check(!TooltipScroll.wheel(0,1,false,false,System.nanoTime()),"no tooltip on screen keeps the wheel");
        TooltipScroll.track(100,500,400,300,4,System.nanoTime());
        check(!TooltipScroll.wheel(0,1,false,false,System.nanoTime())&&TooltipScroll.dy()==0,"top already showing: wheel up goes to the menu");
        check(TooltipScroll.wheel(0,-1,false,false,System.nanoTime())&&TooltipScroll.dy()==-12,"wheel down scrolls a tall tooltip");
        check(TooltipScroll.wheel(0,-1,true,false,System.nanoTime())&&TooltipScroll.dy()==-24,"shift + wheel still scrolls up and down");
        check(TooltipScroll.wheel(-1,0,true,false,System.nanoTime())&&TooltipScroll.dy()==-36,"mac shift + wheel (horizontal) scrolls up and down");
        for(int i=0;i<200;i++)TooltipScroll.wheel(0,-1,false,false,System.nanoTime());
        check(TooltipScroll.dy()==300-4-500-4,"stops with the bottom edge showing");
        check(!TooltipScroll.wheel(0,-1,false,false,System.nanoTime()),"at the bottom the wheel goes to the menu");
        TooltipScroll.track(100,500,400,300,4,System.nanoTime());
        check(TooltipScroll.dy()==300-4-500-4,"same tooltip keeps its place");
        TooltipScroll.track(100,80,400,300,40,System.nanoTime());
        check(TooltipScroll.dy()==0&&!TooltipScroll.wheel(0,-1,false,false,System.nanoTime()),"a tooltip that fits never moves or takes the wheel");
        check(TooltipScroll.wheel(0,1,false,true,System.nanoTime())&&Math.abs(TooltipScroll.scale()-1.15f)<1e-4,"ctrl + wheel zooms");
        TooltipScroll.track(120,80,400,300,40,System.nanoTime());
        check(TooltipScroll.dy()==0&&TooltipScroll.scale()==1f,"a different tooltip starts fresh");
        TooltipScroll.settingsForTests(150,3,3);
        check(TooltipScroll.scale()==1.5f,"base tooltip scale");
        for(int i=0;i<100;i++)TooltipScroll.wheel(0,1,false,true,System.nanoTime());
        check(TooltipScroll.scale()==TooltipScroll.MAX_SCALE,"zoom is capped");
        TooltipScroll.settingsForTests(100,3,3);TooltipScroll.reset();
        String noamm="{\"version\":1,\"config\":[{\"name\":\"Other\",\"enabled\":true},{\"name\":\"Item Tooltip\",\"enabled\":%s,\"configSettings\":{\"Scrollable Tooltips\":%s,\"Tooltip Scale\":100}}]}";
        check(TooltipScroll.noammFlag(noamm.formatted("true","true")),"noamm scrolling detected");
        check(!TooltipScroll.noammFlag(noamm.formatted("false","true"))&&!TooltipScroll.noammFlag(noamm.formatted("true","false")),"noamm feature or setting off");
        check(!TooltipScroll.noammFlag("not json")&&!TooltipScroll.noammFlag("{}"),"unreadable noamm config");
        check(TooltipScroll.athenFlag("{\"scrollableTooltip\":true,\"scrollableTooltip.vertical\":true,\"customTooltip\":false}"),"athen scrollable tooltip detected");
        check(TooltipScroll.athenFlag("{\"scrollableTooltip\":false,\"customTooltip\":true,\"customTooltip.scroll$vertical\":true}"),"athen custom tooltip scrolling detected");
        check(!TooltipScroll.athenFlag("{\"scrollableTooltip\":false,\"customTooltip\":true,\"customTooltip.scroll$vertical\":false}")&&!TooltipScroll.athenFlag("nope"),"athen custom tooltip without scrolling");

        // ---- wiki drop odds and luck ----
        String wiki="""
            <tabber>
            |-|Tier 3=
            {{Mob Drops Table
            |{{Mob Drops Row
             |drop = Null Sphere
             |count = 2-4
             |chance = 100%
             }}
            |{{Mob Drops Row
             |drop = Summoning Eye
             |count = 1
             |chance = 1%
             }}
            }}
            |-|Tier 4=
            {{Mob Drops Table
            |{{Mob Drops Row
             |drop = Judgement Core
             |count = 1
             |chance = 0.075%
             |requirement = Enderman Slayer 7
             }}
            |{{Mob Drops Row
             |drop = Enchanted Book &Ultimate Wise V&
             |count = 1
             |chance = 1/400
             }}
            }}
            </tabber>
            == Behavior ==""";
        var parsed=SlayerDrops.parse(wiki);
        check(parsed.keySet().equals(java.util.Set.of(3,4))&&parsed.get(3).size()==2&&parsed.get(4).size()==2,"wiki tiers "+parsed);
        check("JUDGEMENT_CORE".equals(parsed.get(4).get(0).itemId())&&near(parsed.get(4).get(0).chance(),0.075),"wiki drop to id and chance "+parsed.get(4));
        check(near(parsed.get(4).get(1).chance(),0.25)&&"Enchanted Book (Ultimate Wise V)".equals(parsed.get(4).get(1).name()),"fraction odds and book names");
        check("ENDERSNAKE_RUNE;1".equals(SlayerDrops.resolve("Endersnake Rune"))&&"DYE_BYZANTIUM".equals(SlayerDrops.resolve("Byzantium Dye"))&&"JUDGEMENT_CORE".equals(SlayerDrops.resolve("Judgement Core")),"wiki names for runes and dyes");
        check(near(SlayerDrops.percent("0.0004%"),0.0004)&&SlayerDrops.percent("rare")==0,"percent parsing");
        SlayerDrops.install("Voidgloom Seraph",parsed);
        var st=ProfitTrackers.settings();double oldMf=st.magicFind;boolean oldAuto=st.magicFindAuto;
        st.magicFind=100;
        var luck=SlayerDrops.luck("Voidgloom Seraph",4,"JUDGEMENT_CORE",2000,3);
        check(luck!=null&&near(luck.expected(),2000*0.00075*2)&&near(luck.ratio(),1.0),"luck uses kills × chance × (1 + MF/100)");
        check(SlayerDrops.luckLine(luck).equals("§7Luck §e100% §8(3 vs 3.00 expected)"),"luck line "+SlayerDrops.luckLine(luck));
        check(SlayerDrops.luck("Voidgloom Seraph",3,"NULL_SPHERE",100,100)==null,"common drops have no luck line");
        check(SlayerLuckPage.pct(3,2).equals("§a150% luck")&&SlayerLuckPage.pct(1,2).equals("§c50% luck")&&SlayerLuckPage.pct(1,0).equals("§7—"),"luck page percentages");
        var sp=SlayerDrops.split("Voidgloom Seraph IV");check("Voidgloom Seraph".equals(sp[0])&&(int)sp[1]==4,"bucket split");
        st.magicFindAuto=true;SlayerTimer.readMagicFind(java.util.List.of(" Strength: ❁300","§b Magic Find: §b✯245"));
        check(st.magicFind==245,"magic find from tab list");
        st.magicFindAuto=false;SlayerTimer.readMagicFind(java.util.List.of(" Magic Find: ✯10"));
        check(st.magicFind==245,"manual magic find is kept");
        st.magicFind=100;

        // ---- kill timing and sessions ----
        SlayerTimer.reset();SlayerSessions.resetForTests();
        var sl=new SlayerProfit();sl.setContext(SlayerData.Kind.ENDERMAN,4,true,true);
        long t0=System.currentTimeMillis()-60_000;
        SlayerTimer.started(t0);
        SlayerTimer.sidebar("Voidgloom Seraph IV",java.util.List.of("Slayer Quest","Voidgloom Seraph IV","Combat XP"),t0+20_000);
        check(SlayerTimer.spawnedAt()==0,"no spawn before Slay the boss!");
        SlayerTimer.sidebar("Voidgloom Seraph IV",java.util.List.of("Slayer Quest","Voidgloom Seraph IV","Slay the boss!"),t0+30_000);
        SlayerTimer.completed("Voidgloom Seraph IV",t0+48_500);
        var tt=SlayerTimer.peek("Voidgloom Seraph IV");
        check(tt.lastKill==18_500&&tt.lastQuest==48_500&&tt.best==18_500&&tt.kills==1,"kill and quest time");
        check(SlayerTimer.seconds(18_500).equals("18.5s")&&SlayerTimer.seconds(125_000).equals("2m 05s")&&SlayerTimer.seconds(-1).equals("—"),"time format");
        sl.count("Voidgloom Seraph IV","spawnCost",100_000);
        sl.gain(new ItemGainFeed.Gain("JUDGEMENT_CORE",1,ItemGainFeed.Source.SACKS,null));
        long realNow=System.currentTimeMillis();
        sl.count("Voidgloom Seraph IV","kills",1);
        SlayerSessions.kill(sl,"Voidgloom Seraph IV",realNow);
        var open=SlayerSessions.open();
        check(open!=null&&open.kills==1&&near(open.profit,80_000_000-100_000)&&open.drops.containsKey("JUDGEMENT_CORE"),"first boss's drops and spawn cost count in its session "+(open==null?null:open.profit));
        sl.count("Voidgloom Seraph IV","kills",1);
        SlayerSessions.kill(sl,"Voidgloom Seraph IV",realNow);
        check(SlayerSessions.open().kills==2,"second kill extends the session");
        sl.count("Voidgloom Seraph III","kills",1);
        check(SlayerSessions.done().size()==1&&SlayerSessions.open().bucket.equals("Voidgloom Seraph III"),"switching tier starts a new session");
        SlayerSessions.tick(sl,System.currentTimeMillis()+SlayerSessions.IDLE_MS+1);
        check(SlayerSessions.open()==null&&SlayerSessions.done().size()==2&&SlayerSessions.done().get(0).kills==2,"idle closes the session");
        var first=SlayerSessions.done().get(0);first.activeMs=3_600_000;
        check(near(first.perHour(),80_000_000-100_000),"profit per hour");
        var luckTip=sl.itemExtra("JUDGEMENT_CORE",sl.view(true),sl.view(false));
        st.luckTooltip=false;check(sl.itemExtra("JUDGEMENT_CORE",sl.view(true),sl.view(false)).isEmpty(),"luck hover lines can be switched off");st.luckTooltip=true;
        check(luckTip.size()>=3&&luckTip.get(0).contains("0.075% base, 100 MF")&&luckTip.stream().anyMatch(l->l.contains("Luck §a")),"luck on the tracker hover "+luckTip);
        st.magicFind=oldMf;st.magicFindAuto=oldAuto;SlayerSessions.resetForTests();SlayerTimer.reset();

        // ---- craft flips ----
        var bz=new java.util.HashMap<String,SkyData.Bazaar>();
        bz.put("ENCHANTED_COAL",new SkyData.Bazaar(200,190,500_000,500_000));
        bz.put("COAL",new SkyData.Bazaar(1.3,0.9,9e6,9e6));
        bz.put("ENCHANTED_COAL_BLOCK",new SkyData.Bazaar(40_000,38_000,100_000,90_000));
        bz.put("THIN_ITEM",new SkyData.Bazaar(1_000_000,900_000,10,10));
        CraftCost.install("ENCHANTED_COAL",java.util.List.of(new CraftCost.Recipe(java.util.List.of(new CraftCost.Input("COAL",160)),1)));
        CraftCost.install("ENCHANTED_COAL_BLOCK",java.util.List.of(new CraftCost.Recipe(java.util.List.of(new CraftCost.Input("ENCHANTED_COAL",160)),1)));
        CraftCost.install("THIN_ITEM",java.util.List.of(new CraftCost.Recipe(java.util.List.of(new CraftCost.Input("COAL",1)),1)));
        double oldTax=st.flipTax,oldWeek=st.flipMinWeek;st.flipTax=1.25;st.flipMinWeek=50_000;
        var flipList=CraftFlips.compute(bz);
        check(flipList.size()==1&&flipList.get(0).id().equals("ENCHANTED_COAL_BLOCK"),"flips: profitable, liquid, ingredients on the bazaar "+flipList);
        var fl=flipList.get(0);
        check(near(fl.cost(),32_000)&&near(fl.sell(),40_000*0.9875)&&near(fl.profit(),40_000*0.9875-32_000),"flip maths");
        check(CraftFlips.detail(fl).stream().anyMatch(l->l.contains("160× §fEnchanted Coal")||l.contains("160× §fENCHANTED_COAL")),"flip detail lists ingredients "+CraftFlips.detail(fl));
        // Competition, weekly sales and the order orderBook.
        check(CraftFlips.competition(new SkyData.Bazaar(1,1,700_000,0))==null&&fl.competition()==null,"no order-orderBook data means no competition rating");
        check(CraftFlips.competition(new SkyData.Bazaar(100,90,700_000,0,8,20_000,1))==CraftFlips.Competition.LOW,"few offers and under half a day listed is low competition");
        check(CraftFlips.competition(new SkyData.Bazaar(100,90,700_000,0,60,300_000,4))==CraftFlips.Competition.MEDIUM,"3 days listed is medium");
        check(CraftFlips.competition(new SkyData.Bazaar(100,90,700_000,0,60,1_200_000,2))==CraftFlips.Competition.HIGH,"12 days of stock ahead is high");
        check(CraftFlips.competition(new SkyData.Bazaar(100,90,700_000,0,30,10_000,16))==CraftFlips.Competition.HIGH,"many offers packed at the best price is high");
        check(near(new SkyData.Bazaar(1,1,700_000,0,1,100_000,1).daysListed(),1),"days listed = listed / daily instant buys");
        var orderBook=SkyData.parseBazaar("{\"products\":{\"X\":{\"quick_status\":{\"buyPrice\":100,\"sellPrice\":90,\"buyMovingWeek\":7000,\"sellMovingWeek\":1,\"buyOrders\":64,\"buyVolume\":2500},"
            +"\"buy_summary\":[{\"amount\":5,\"pricePerUnit\":100,\"orders\":1},{\"amount\":5,\"pricePerUnit\":100.05,\"orders\":3},{\"amount\":5,\"pricePerUnit\":101,\"orders\":9}]}}}").get("X");
        check(orderBook.offers()==64&&near(orderBook.listed(),2500)&&orderBook.nearTop()==4&&near(orderBook.daysListed(),2.5),"sell-offer side parsed from buy_summary "+orderBook);
        var bzBook=new java.util.HashMap<>(bz);bzBook.put("ENCHANTED_COAL_BLOCK",new SkyData.Bazaar(40_000,38_000,100_000,90_000,400,90_000,20));
        var crowded=CraftFlips.compute(bzBook).get(0);
        check(crowded.competition()==CraftFlips.Competition.HIGH&&crowded.market().offers()==400,"flip carries its market");
        check(CraftFlips.detail(crowded).stream().anyMatch(l->l.contains("Sells")&&l.contains("/week"))&&CraftFlips.detail(crowded).stream().anyMatch(l->l.contains("Competition")&&l.contains("High")),"detail shows weekly sales and competition "+CraftFlips.detail(crowded));
        st.flipHideCrowded=true;check(CraftFlips.compute(bzBook).isEmpty(),"hide crowded flips");st.flipHideCrowded=false;
        check(DmHome.catalog().stream().noneMatch(f->f.id().equals("slayer-luck")||f.id().equals("slayer-profit-history")),"slayer profit and luck menus are command-only");
        // Recipe index: saved once, read in one go, refreshed only when old.
        try{
            var dir=java.nio.file.Files.createTempDirectory("dm-flip-index");var file=dir.resolve(CraftFlips.INDEX);
            long idxT0=1_800_000_000_000L,day=86_400_000L;
            CraftFlips.resetIndexForTests();
            CraftFlips.markFetchedForTests("ENCHANTED_COAL_BLOCK",idxT0);CraftFlips.markFetchedForTests("ENCHANTED_COAL",idxT0);CraftFlips.markFetchedForTests("NOT_A_RECIPE_ITEM",idxT0);
            CraftFlips.writeIndex(file);
            var text=java.nio.file.Files.readString(file);
            check(text.contains("\"ENCHANTED_COAL\"")&&text.contains("\"COAL\",160")&&text.contains("\"NOT_A_RECIPE_ITEM\":{\"t\":"+idxT0+",\"r\":null}"),"index keeps recipes and failed fetches "+text);
            CraftFlips.resetIndexForTests();CraftFlips.readIndex(file);
            var ids=java.util.List.of("ENCHANTED_COAL_BLOCK","ENCHANTED_COAL","NOT_A_RECIPE_ITEM","BRAND_NEW");
            CraftFlips.plan(ids,idxT0+day/2);
            check(CraftFlips.total()==4&&CraftFlips.loaded()==3,"saved items count as loaded at once; only new items wait");
            CraftFlips.plan(ids,idxT0+2*day);
            check(CraftFlips.loaded()==2,"a failed fetch is retried after a day");
            CraftFlips.plan(ids,idxT0+8*day);
            check(CraftFlips.loaded()==2&&CraftFlips.loading(),"week-old recipes stay loaded while refreshing quietly");
            java.nio.file.Files.writeString(file,"{broken");CraftFlips.resetIndexForTests();CraftFlips.readIndex(file);CraftFlips.plan(ids,idxT0);
            check(CraftFlips.loaded()==0,"damaged index is ignored, not fatal");
            CraftFlips.resetIndexForTests();
        }catch(java.io.IOException e){throw new AssertionError(e);}
        st.flipTax=oldTax;st.flipMinWeek=oldWeek;
        check(CraftFlips.bazaarMenu("Bazaar ➜ Mining")&&!CraftFlips.bazaarMenu("Large Chest"),"bazaar menu titles");

        // ---- storage value ----
        check(ChestValue.storage("Large Chest")&&ChestValue.storage("Backpack (Slot #2)")&&ChestValue.storage("Ender Chest (1/9)")&&ChestValue.storage("Personal Vault")
            &&!ChestValue.storage("Bazaar ➜ Mining")&&!ChestValue.storage("SkyBlock Menu")&&!ChestValue.storage("Enchanted Agronomy Sack"),"which menus are storage");
        var cvRows=ChestValue.rows(new ChestValue.Total(81_000_000,java.util.List.of(new ChestValue.Line("JUDGEMENT_CORE","Judgement Core",1,80_000_000),new ChestValue.Line("NULL_SPHERE","Null Sphere",500,1_000_000)),2),1);
        check(cvRows.size()==3&&cvRows.get(0)[1].equals("§681M")&&cvRows.get(1)[0].equals("§fJudgement Core")&&cvRows.get(2)[0].equals("§8+1 more items"),"storage rows");
        SkyData.install(new SkyData.Prices(Map.of(),Map.of(),0),new SkyData.Items(Map.of(),Map.of(),Map.of(),Set.of(),Map.of()));

        return checks;
    }
}
