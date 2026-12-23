package dev.dm.spotify;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Regression cases for reproduced stale values, failure recovery and menu text. No network/game. */
final class ReliabilityChecks {
    private static int checks;
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    private static void rejects(Runnable action,String label){boolean rejected=false;try{action.run();}catch(RuntimeException e){rejected=true;}check(rejected,label);}
    static int run(){
        checks=0;var oldPrices=SkyData.prices();var oldItems=SkyData.items();
        try{
            data();retry();recipes();outage();flips();tooltip();text();palette();
        }catch(Exception e){throw new AssertionError("Reliability fixtures",e);}
        finally{SkyData.install(oldPrices,oldItems);}
        return checks;
    }
    private static void data()throws Exception{
        long now=1_000_000;
        for(String body:List.of("{broken","{\"error\":\"offline\"}","null","[{}]")){
            check(LastSold.parseAuction(body,now)==null,"Invalid auction history stays unknown: "+body);
            check(LastSold.parseBazaar(body,now)==null,"Invalid bazaar history stays unknown: "+body);
        }
        check(LastSold.parseAuction("[]",now).soldAt()==0,"A valid empty history is still never-sold");
        rejects(()->SkyData.parseBazaar("{\"success\":false}"),"API error is not an empty snapshot");
        rejects(()->SkyData.parseBazaar("{\"products\":{}}"),"Empty bazaar cannot replace all prices");
        rejects(()->SkyData.parseBin("{\"error\":\"offline\"}"),"BIN error rejected");
        rejects(()->SkyData.parseBin("{\"X\":-1}"),"Negative BIN rejected");
        rejects(()->SkyData.build("{\"success\":false}",null,null,null),"Invalid items rejected");
        var path=Files.createTempDirectory("dm-cache-check-").resolve("bazaar.json");
        try{
            Files.writeString(path,EconomyToolsChecks.BAZAAR);var calls=new AtomicInteger();
            var valid=SkyData.cacheValidated(EconomyToolsChecks.BAZAAR,path,b->{calls.incrementAndGet();return SkyData.parseBazaar(b);});
            check(calls.get()==1&&!valid.isEmpty(),"One parse per successful response");
            rejects(()->SkyData.cacheValidated("{\"success\":false}",path,SkyData::parseBazaar),"Bad network data rejected before writing");
            check(Files.readString(path).equals(EconomyToolsChecks.BAZAAR),"Valid disk snapshot survives invalid response");
        }finally{Files.deleteIfExists(path);Files.deleteIfExists(path.getParent());}
        var before=SkyData.prices();SkyData.publishPrices(null,null);
        check(SkyData.prices()==before,"Both failed sources preserve snapshot identity and version");
        SkyData.publishPrices(Map.of("CHECK",new SkyData.Bazaar(2,1)),null);
        check(SkyData.prices().bin()==before.bin()&&SkyData.prices().version()==before.version()+1,"Independent source failure keeps its old values");
        var info=SkyData.build(EconomyToolsChecks.ITEMS,null,null,null).byId().get("HYPERION");
        check(info.gemstoneSlots().size()==2&&info.upgradeCosts().size()==5,"Slim item metadata retains both costing arrays");
        var itemRoot=com.google.gson.JsonParser.parseString(EconomyToolsChecks.ITEMS).getAsJsonObject();
        itemRoot.getAsJsonArray("items").get(0).getAsJsonObject().add("upgrade_costs",com.google.gson.JsonNull.INSTANCE);
        itemRoot.getAsJsonArray("items").get(2).getAsJsonObject().add("gemstone_slots",new com.google.gson.JsonObject());
        var tolerant=SkyData.build(itemRoot.toString(),null,null,null);
        check(tolerant.byId().get("NULL_SPHERE").upgradeCosts()==null&&tolerant.byId().get("SUMMONING_EYE").gemstoneSlots()==null,"Malformed optional arrays do not reject the catalogue");
        check(tolerant.byId().get("HYPERION").gemstoneSlots().size()==2,"Other items retain valid costing arrays");
        var request=SkyData.class.getDeclaredMethod("request",String.class,int.class);request.setAccessible(true);
        var req=(java.net.http.HttpRequest)request.invoke(null,SkyData.ITEMS,30);
        check(req.timeout().orElseThrow().getSeconds()==30&&req.headers().firstValue("Accept").orElse("").equals("application/json"),"Snapshot request retains 30-second timeout and JSON header");
        long epoch=SkyData.itemVersion();SkyData.install(SkyData.prices(),SkyData.items());
        check(SkyData.itemVersion()>epoch,"Same-sized metadata refresh invalidates tooltip values");
    }
    private static void retry(){
        var r=new RequestBackoff();long now=1_000_000;
        check(r.ready("x",now),"First request allowed");r.failed("x",now);
        check(!r.ready("x",now+29_999)&&r.ready("x",now+30_000),"First failure waits 30 seconds");
        r.failed("x",now+30_000);check(!r.ready("x",now+89_999)&&r.ready("x",now+90_000),"Consecutive failures back off");
        long epoch=r.revision(now+89_999);check(r.revision(now+90_000)>epoch,"Due retry invalidates cached loading result");
        long due=r.revision(now+90_000);check(r.revision(now+90_001)==due,"Retry deadline invalidates once rather than every frame");
        r.succeeded("x");check(r.ready("x",now),"Success clears deadline");
        String id="AUDIT_STALE_SALE";var old=new LastSold.Sale(25,25,1,1);LastSold.install(id,old);var calls=new AtomicInteger();
        long at=LastSold.FOUND_MS+10;
        for(int n=0;n<100;n++)LastSold.lookup(id,false,at+n,url->{calls.incrementAndGet();return "{bad";});
        check(calls.get()==1&&LastSold.sale(id)==old,"Repeated hover failures preserve last sale and make one request");
        LastSold.lookup(id,false,at+30_000,url->{calls.incrementAndGet();return "[{\"avg\":50,\"volume\":1,\"time\":\"2026-12-20T00:00:00Z\"}]";});
        check(calls.get()==2&&LastSold.sale(id).buy()==50,"Last sale recovers after deadline");LastSold.install(id,null);
    }
    private static void recipes()throws Exception{
        var dir=Files.createTempDirectory("dm-recipe-check-");var path=dir.resolve("item.json");
        String id="AUDIT_RECIPE",body="{\"recipe\":{\"A1\":\"COAL:2\"}}";long now=System.currentTimeMillis();var calls=new AtomicInteger();
        try{
            Files.writeString(path,body);
            CraftCost.loadRecipe(id,true,path,url->{calls.incrementAndGet();return "{\"error\":\"offline\"}";},now);
            check(CraftCost.cached(id).getFirst().inputs().getFirst().amount()==2,"Invalid refresh keeps known disk recipe");
            check(Files.readString(path).equals(body),"Invalid recipe never replaces the disk cache");
            for(int n=0;n<100;n++)CraftCost.loadRecipe(id,true,path,url->{calls.incrementAndGet();return null;},now+n);
            check(calls.get()==1,"Repeated recipe failures do not refetch every hover");
            CraftCost.loadRecipe(id,true,path,url->{calls.incrementAndGet();return "{\"recipe\":{\"A1\":\"COAL:3\"}}";},now+30_000);
            check(calls.get()==2&&CraftCost.cached(id).getFirst().inputs().getFirst().amount()==3,"Recipe recovers after retry deadline");
        }finally{Files.deleteIfExists(path);Files.deleteIfExists(dir);}
    }
    private static void outage()throws Exception{
        var dir=Files.createTempDirectory("dm-outage-check-");long now=System.currentTimeMillis()+60_000;var count=new AtomicInteger();
        try{
            var failed=CraftCost.loadRecipe("AUDIT_OUTAGE_A",true,dir.resolve("a.json"),url->{count.incrementAndGet();return null;},now);
            var deferred=CraftCost.loadRecipe("AUDIT_OUTAGE_B",true,dir.resolve("b.json"),url->{count.incrementAndGet();return null;},now+1);
            check(failed==CraftCost.LoadResult.FAILED&&deferred==CraftCost.LoadResult.DEFERRED&&count.get()==1,"Outage pauses requests across different recipe ids");
            check(CraftCost.cached("AUDIT_OUTAGE_A")==null&&CraftCost.cached("AUDIT_OUTAGE_B")==null,"Transient failure is not recorded as no recipe");
            var recovered=CraftCost.loadRecipe("AUDIT_OUTAGE_A",true,dir.resolve("a.json"),url->{count.incrementAndGet();return "";},now+30_000);
            check(recovered==CraftCost.LoadResult.LOADED&&CraftCost.cached("AUDIT_OUTAGE_A").isEmpty(),"Definite 404 remains distinguishable from failure");
        }finally{try(var files=Files.list(dir)){for(var f:files.toList())Files.deleteIfExists(f);}Files.deleteIfExists(dir);}
    }
    private static void flips()throws Exception{
        var market=new HashMap<>(Map.of("AUDIT_PRODUCT",new SkyData.Bazaar(100,90,1_000_000,1_000_000),"AUDIT_MATERIAL",new SkyData.Bazaar(10,9,1_000_000,1_000_000)));
        for(int i=0;i<98;i++)market.put("AUDIT_DUMMY_"+i,new SkyData.Bazaar(0,0));
        SkyData.install(new SkyData.Prices(market,Map.of(),71),SkyData.items());
        CraftCost.install("AUDIT_PRODUCT",List.of(new CraftCost.Recipe(List.of(new CraftCost.Input("AUDIT_MATERIAL",1)),1)));
        var c=CraftFlips.class;String[] fields={"indexRead","total","loaded","wantedAt","dirty","builtFor","flips"};var saved=new HashMap<String,Object>();
        for(String name:fields){var f=c.getDeclaredField(name);f.setAccessible(true);saved.put(name,f.get(null));}
        var queueField=c.getDeclaredField("QUEUE");queueField.setAccessible(true);var queue=(Deque<String>)queueField.get(null);var savedQueue=new ArrayList<>(queue);queue.clear();
        var settings=EconomyTools.settings();double tax=settings.flipTax,min=settings.flipMinWeek;boolean forge=settings.flipForge,crowded=settings.flipHideCrowded;
        try{
            for(var e:Map.<String,Object>of("indexRead",true,"total",100,"loaded",100,"wantedAt",System.currentTimeMillis(),"dirty",0).entrySet()){var f=c.getDeclaredField(e.getKey());f.setAccessible(true);f.set(null,e.getValue());}
            settings.flipMinWeek=0;settings.flipHideCrowded=false;settings.flipTax=1.25;
            var step=c.getDeclaredMethod("step");step.setAccessible(true);step.invoke(null);var f=c.getDeclaredField("flips");f.setAccessible(true);
            var before=(List<CraftFlips.Flip>)f.get(null);settings.flipTax=1.26;step.invoke(null);var after=(List<CraftFlips.Flip>)f.get(null);
            check(after!=before&&after.getFirst().profit()==CraftFlips.compute(market).getFirst().profit(),"Actual flip worker recomputes for 0.01% tax change");
            var retries=CraftCost.class.getDeclaredField("RETRY");retries.setAccessible(true);((RequestBackoff)retries.get(null)).failed("AUDIT_BLOCKED",System.currentTimeMillis());
            var loaded=c.getDeclaredField("loaded");loaded.setAccessible(true);loaded.setInt(null,75);queue.add("AUDIT_BLOCKED");settings.flipTax=1.27;step.invoke(null);
            var stalled=(List<CraftFlips.Flip>)f.get(null);
            check(stalled.getFirst().profit()==CraftFlips.compute(market).getFirst().profit(),"Tax changes recompute even when recipe loading is paused mid-batch");
            check(!new CraftFlips.BuildKey(1,1,0,1,true,false).equals(new CraftFlips.BuildKey(1,1001,0,1,true,false)),"Full recipe versions do not collide at 1000");
        }finally{
            settings.flipTax=tax;settings.flipMinWeek=min;settings.flipForge=forge;settings.flipHideCrowded=crowded;queue.clear();queue.addAll(savedQueue);
            for(String name:fields){var f=c.getDeclaredField(name);f.setAccessible(true);f.set(null,saved.get(name));}
        }
    }
    private static void tooltip()throws Exception{
        EconomyToolsChecks.install();
        
        var tag=new net.minecraft.nbt.CompoundTag();tag.putString("id","HYPERION");
        var data=net.minecraft.world.item.component.CustomData.of(tag);
        var first=ItemValueTooltip.lines(data,1);check(first!=null,"Flat custom data remains supported");
        var field=ItemValueTooltip.class.getDeclaredField("lastTag");field.setAccessible(true);Object copy=field.get(null);
        check(ItemValueTooltip.lines(data,1)==first&&field.get(null)==copy,"Same immutable component reuses copied NBT and rendered lines");
        var wrapper=new net.minecraft.nbt.CompoundTag();wrapper.put("ExtraAttributes",tag);
        data=net.minecraft.world.item.component.CustomData.of(wrapper);
        var wrapped=ItemValueTooltip.lines(data,1);
        check(wrapped!=null&&wrapped[0].stream().map(c->c.getString()).toList().equals(first[0].stream().map(c->c.getString()).toList()),"Legacy ExtraAttributes matches flat item values");
        var old=field.get(null);tag.putInt("hot_potato_count",10);
        data=net.minecraft.world.item.component.CustomData.of(tag);
        check(ItemValueTooltip.lines(data,1)!=first&&field.get(null)!=old,"Replacing custom data recomputes costs");
        var settings=EconomyTools.settings();int ench=settings.enchantCap,stars=settings.starCap;
        try{
            settings.enchantCap=0;settings.starCap=10;var a=ItemValueTooltip.lines(data,1);
            settings.enchantCap=1;settings.starCap=0;var b=ItemValueTooltip.lines(data,1);
            check(a!=b,"Enchantment/star caps that formerly collided have separate cache entries");
            SkyData.install(SkyData.prices(),SkyData.items());
            check(ItemValueTooltip.lines(data,1)!=b,"Same-sized metadata replacement rebuilds tooltip");
        }finally{settings.enchantCap=ench;settings.starCap=stars;}
    }
    private static void text(){
        java.util.function.ToIntFunction<String> width=s->s.codePointCount(0,s.length());
        check(TextFit.fit("a😀bc",3,width).equals("a😀…"),"Fitting never splits a surrogate pair");
        check(TextFit.fit("abc",0,width).isEmpty(),"No text when no space");
        check(!TextFit.fit("ab§cdef",4,String::length).contains("§…"),"Formatting introducer is never stranded before ellipsis");
        check(TextFit.fit("abc",1,s->s.codePointCount(0,s.length())*2).isEmpty(),"Ellipsis must fit");
        check(TextFit.preview("x".repeat(46)+"😀tail",48).equals("x".repeat(46)+"😀…"),"Chat-copy preview keeps emoji whole");
        var calls=new AtomicInteger();TextFit.fit("x".repeat(10_000),20,s->{calls.incrementAndGet();return s.length();});
        check(calls.get()<20,"Long text fitting needs fewer than 20 measurements");
    }
    private static void palette(){
        var s=new PalettePresence();var world=new Object();
        check(s.update(world,true,true),"Palette activates immediately");
        check(s.update(world,true,false)&&s.update(world,true,true),"Single sidebar gap does not flap palette");
        check(s.update(world,true,false)&&s.update(world,true,false)&&!s.update(world,true,false),"Sustained exit deactivates once");
        check(s.update(world,true,true)&&!s.update(world,false,true),"User toggle disables immediately");
        check(s.update(world,true,true)&&!s.update(new Object(),true,false),"World change resets immediately");
    }
}
