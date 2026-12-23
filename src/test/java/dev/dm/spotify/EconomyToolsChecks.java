package dev.dm.spotify;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import java.nio.file.*;
import java.util.*;

/** Profit trackers, price lookups, SkyHanni import and item value, all from fixed fixtures. */
final class EconomyToolsChecks {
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

        // ---- item value ----
        var hype=new CompoundTag();
        hype.putString("id","HYPERION");hype.putInt("rarity_upgrades",1);hype.putInt("hot_potato_count",15);hype.putInt("upgrade_level",7);
        hype.putString("modifier","withered");
        var ench=new CompoundTag();ench.putInt("ultimate_wise",5);ench.putInt("sharpness",6);ench.putInt("unknown_thing",3);hype.put("enchantments",ench);
        var gems=new CompoundTag();gems.putString("SAPPHIRE_0","PERFECT");var gc=new CompoundTag();gc.putString("quality","FLAWLESS");gems.put("COMBAT_0",gc);gems.putString("COMBAT_0_gem","SAPPHIRE");
        var unlocked=new ListTag();unlocked.add(StringTag.valueOf("SAPPHIRE_0"));unlocked.add(StringTag.valueOf("COMBAT_0"));gems.put("unlocked_slots",unlocked);
        hype.put("gems",gems);
        var r=ItemValue.of(hype);
        double sell=EconomyTools.settings().valueSource==SkyData.Source.INSTANT_SELL?1:0;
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

        // ---- enchanted books ----
        var mixed=new CompoundTag();mixed.putString("id","ENCHANTED_BOOK");var me=new CompoundTag();me.putInt("ultimate_wise",5);me.putInt("sharpness",6);mixed.put("enchantments",me);
        check(near(ItemValue.of(mixed).total(),150_000+40_000),"mixed book is the sum of its enchants");
        var single=new CompoundTag();single.putString("id","ENCHANTED_BOOK");var se=new CompoundTag();se.putInt("ultimate_wise",5);single.put("enchantments",se);
        check(near(ItemValue.of(single).total(),150_000)&&ItemValue.of(single).parts().isEmpty(),"single book priced whole");
        String bookStrip=ItemValueTooltip.build(single,1)[0].get(0).getString();
        check(bookStrip.contains("§7buy §6200k")&&bookStrip.contains("§7sell §6150k")&&bookStrip.contains("spread §c-25%"),"book shows bazaar buy/sell "+bookStrip);

        var st=EconomyTools.settings();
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


        var migrated=EconomyTools.decode("{\"settings\":{\"panelX\":0.4,\"panelScale\":1.5,\"flipTax\":0.75,\"valuePanel\":false},\"trackers\":{\"slayer\":{\"secretData\":1}}}",true);
        check(near(migrated.panelX,.4)&&near(migrated.panelScale,1.5)&&near(migrated.flipTax,.75)&&!migrated.valuePanel,"retained tools read their old settings without importing tracker history");
        var names=DmHome.catalog().stream().map(DmHome.Feature::id).toList();
        check(names.containsAll(List.of("craft-flips","item-value","tooltip-scroll","chat-copy")),"all four requested tool entry points remain");
        for(String removed:List.of("ProfitTrackers","SlayerProfit","FishingProfit","CorpseProfit","ExcavatorProfit","ItemGainFeed","SlayerTimer","SlayerSessions","SlayerLuckPage","ProfitDashboardPage","DrtPanelRenderer","ChestValue"))
            check(EconomyToolsChecks.class.getClassLoader().getResource("dev/dm/spotify/"+removed+".class")==null,"removed replacement is absent, not just hidden: "+removed);
        var oldOff=EconomyTools.decode("{\"valueTooltip\":false,\"valuePanel\":true,\"panelX\":0.4,\"panelScale\":1.5}",false);
        check(!oldOff.itemValuesEnabled&&oldOff.valuePanel&&!oldOff.valueTooltip&&near(oldOff.panelX,.4)&&near(oldOff.panelScale,1.5),"old module Off applies to both displays without resetting appearance preferences");
        var explicit=EconomyTools.decode("{\"itemValuesEnabled\":true,\"valueTooltip\":false,\"valuePanel\":true}",false);
        check(explicit.itemValuesEnabled&&!explicit.valueTooltip&&explicit.valuePanel,"new explicit master keeps independent tooltip/panel preferences");
        var oldLegacyOff=EconomyTools.decode("{\"settings\":{\"valueTooltip\":false,\"valuePanel\":true}}",true);
        check(!oldLegacyOff.itemValuesEnabled,"legacy price settings also retain the old disabled module state");
        var current=EconomyTools.settings();boolean master=current.itemValuesEnabled,tooltip=current.valueTooltip,side=current.valuePanel;
        var card=DmHome.catalog().stream().filter(f->f.id().equals("item-value")).findFirst().orElseThrow();
        var editor=ItemValueScreens.panelModel();double beforeX=current.panelX,beforeScale=current.panelScale;
        try{
            for(boolean enabled:new boolean[]{false,true})for(boolean lore:new boolean[]{false,true})for(boolean panelOn:new boolean[]{false,true}){
                current.itemValuesEnabled=enabled;current.valueTooltip=lore;current.valuePanel=panelOn;
                check(card.state().getAsBoolean()==enabled&&editor.enabled().getAsBoolean()==enabled,"library and editor share the same module switch");
                check(EconomyTools.tooltipValuesVisible()==(enabled&&lore)&&EconomyTools.sideValuePanelVisible()==(enabled&&panelOn),"master switch gates both displays while retaining separate options");
                if(!EconomyTools.sideValuePanelVisible()){
                    editor.draw(null); // A disabled preview must not access its renderer/font at all.
                    check(true,"disabled side-panel preview performs no rendering");
                }
            }
            check(current.panelX==beforeX&&current.panelScale==beforeScale,"visibility changes do not move or resize the panel");
        }finally{current.itemValuesEnabled=master;current.valueTooltip=tooltip;current.valuePanel=side;}
        return checks;
    }
}
