package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/**
 * Public SkyBlock reference data used by item value and Bazaar flips: bazaar quick status,
 * lowest BIN, Hypixel's item list (names, NPC prices, icons, upgrade/gemstone costs) and the public
 * SkyHanni repo item lists. Same sources SkyHanni reads, so values match. Everything is fetched on
 * one background thread, cached under config/dm-skydata and published as immutable snapshots;
 * render and tick code only ever read the current snapshot.
 */
final class SkyData {
    enum Source { INSTANT_BUY, INSTANT_SELL }
    /**
     * Instant-buy / instant-sell prices and items moved in the last week (buyWeek = bought instantly).
     * offers / listed describe the sell-offer side (what you compete with when selling): number of
     * sell offers, items listed in them, and offers priced within 0.1% of the best one.
     */
    record Bazaar(double buy,double sell,double buyWeek,double sellWeek,int offers,double listed,int nearTop) {
        Bazaar(double buy,double sell){this(buy,sell,0,0);}
        Bazaar(double buy,double sell,double buyWeek,double sellWeek){this(buy,sell,buyWeek,sellWeek,0,0,0);}
        /** Days of normal instant-buy sales needed to sell the items already listed ahead of you. */
        double daysListed(){return buyWeek<=0?Double.POSITIVE_INFINITY:listed/(buyWeek/7);}
    }
    record Info(String id,String name,String tier,String material,String model,String skin,String skinSignature,double npc,JsonArray gemstoneSlots,JsonArray upgradeCosts) {}
    record Prices(Map<String,Bazaar> bazaar,Map<String,Double> bin,long version) {}
    record Items(Map<String,Info> byId,Map<String,String> byName,Map<String,Set<String>> slayer,Set<String> fishing,Map<String,String> reforgeStones) {}

    static final String BAZAAR="https://api.hypixel.net/v2/skyblock/bazaar";
    static final String BIN="https://api.eliteskyblock.com/resources/auctions/neu?mode=smooth";
    static final String ITEMS="https://api.hypixel.net/v2/resources/skyblock/items";
    static final String REFORGES="https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/reforgestones.json";
    private static final long PRICE_MS=5*60_000L,ITEM_MS=6*60*60_000L;

    private static volatile Prices prices=new Prices(Map.of(),Map.of(),0);
    private static volatile Items items=new Items(Map.of(),Map.of(),Map.of(),Set.of(),Map.of());
    private static volatile long itemVersion;
    private static volatile String status="Prices not loaded yet.";
    private static ScheduledExecutorService worker;
    private static HttpClient http;

    private SkyData(){}
    static Path folder(){return FabricLoader.getInstance().getConfigDir().resolve("dm-skydata");}
    static Prices prices(){return prices;}
    static Items items(){return items;}
    static String status(){return status;}
    static long itemVersion(){return itemVersion;}

    static synchronized void start(){
        if(worker!=null)return;
        worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"DM SkyBlock data");t.setDaemon(true);t.setPriority(Thread.MIN_PRIORITY);return t;});
        http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
        worker.execute(SkyData::loadCache);
        LastSold.start();
        worker.scheduleWithFixedDelay(SkyData::refreshItems,1,ITEM_MS,TimeUnit.MILLISECONDS);
        worker.scheduleWithFixedDelay(SkyData::refreshPrices,2_000,PRICE_MS,TimeUnit.MILLISECONDS);
    }
    static synchronized void stop(){LastSold.stop();if(worker!=null){worker.shutdownNow();worker=null;}}
    /** Runs low-priority work (recipe downloads) on the data thread. */
    static boolean background(Runnable task){var w=worker;if(w==null)return false;try{w.execute(task);return true;}catch(RejectedExecutionException e){return false;}}
    static String download(String url){return download(url,20);}
    private static HttpRequest request(String url,int timeoutSeconds){return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(timeoutSeconds)).header("User-Agent","DM-Mod/1.0").header("Accept","application/json").GET().build();}
    static String download(String url,int timeoutSeconds){
        try{var req=request(url,timeoutSeconds);
            var res=http.send(req,HttpResponse.BodyHandlers.ofString());return res.statusCode()==200?res.body():res.statusCode()==404?"":null;
        }catch(InterruptedException e){Thread.currentThread().interrupt();return null;}catch(Exception e){return null;}
    }
    static void refreshNow(){var w=worker;if(w!=null){w.execute(SkyData::refreshItems);w.execute(SkyData::refreshPrices);}}

    // ---------- lookups (any thread) ----------
    /** SkyHanni's tracker price: the configured bazaar side, else lowest BIN, never below the NPC price. */
    static double trackerPrice(String id,Source source){
        if(id==null||id.isEmpty())return 0;
        if(id.equals("SKYBLOCK_COIN"))return 1;
        return Math.max(marketPrice(id,source),npc(id));
    }
    static double marketPrice(String id,Source source){
        var p=prices;String key=bazaarKey(id);
        var b=p.bazaar().get(key);
        if(b!=null){double v=source==Source.INSTANT_BUY?b.buy():b.sell();if(v>0)return v;double o=source==Source.INSTANT_BUY?b.sell():b.buy();if(o>0)return o;}
        Double bin=p.bin().get(id);if(bin!=null&&bin>0)return bin;
        return LastSold.price(b!=null?key:id,source);
    }
    /** When the price comes from the last sale (nothing listed right now): that sale's time, else 0. */
    static long lastSoldAt(String id){
        var p=prices;String key=bazaarKey(id);var b=p.bazaar().get(key);
        if(b!=null&&(b.buy()>0||b.sell()>0))return 0;
        Double bin=p.bin().get(id);if(bin!=null&&bin>0)return 0;
        var s=LastSold.sale(b!=null?key:id);return s==null?0:s.soldAt();
    }
    static double npc(String id){var i=items.byId().get(id);return i==null?0:i.npc();}
    /** Tracker IDs write enchantments as NAME;LEVEL; the bazaar lists them as ENCHANTMENT_NAME_LEVEL. */
    private static volatile Prices keyCacheFor;
    private static volatile Map<String,String> keyCache=new ConcurrentHashMap<>();
    static String bazaarKey(String id){
        var p=prices;
        if(keyCacheFor!=p){keyCache=new ConcurrentHashMap<>();keyCacheFor=p;}
        return keyCache.computeIfAbsent(id,SkyData::computeBazaarKey);
    }
    private static String computeBazaarKey(String id){
        var b=prices.bazaar();
        int semi=id.indexOf(';');
        if(semi>0&&id.substring(semi+1).matches("\\d+")){
            String book="ENCHANTMENT_"+id.substring(0,semi)+"_"+id.substring(semi+1);
            if(b.containsKey(book))return book;
        }
        // NEU-style damage IDs (RAW_FISH-2) are RAW_FISH:2 on the bazaar.
        int dash=id.lastIndexOf('-');
        if(dash>0&&id.substring(dash+1).matches("\\d+")&&b.containsKey(id.substring(0,dash)+":"+id.substring(dash+1)))return id.substring(0,dash)+":"+id.substring(dash+1);
        return id;
    }
    private static boolean isEnchant(String name){
        var b=prices.bazaar();if(b.containsKey("ENCHANTMENT_"+name+"_1"))return true;
        for(int level=2;level<=10;level++)if(b.containsKey("ENCHANTMENT_"+name+"_"+level))return true;
        return false;
    }
    static Info info(String id){return items.byId().get(id);}

    /** Display name → internal ID, following the same conventions SkyHanni's trackers store. */
    static String idForName(String display){
        if(display==null)return null;
        String name=SkyText.clean(display).trim();
        if(name.isEmpty())return null;
        if(name.endsWith(" Pet"))name=name.substring(0,name.length()-4);
        if(name.equalsIgnoreCase("Coins")||name.equalsIgnoreCase("SkyBlock Coins"))return "SKYBLOCK_COIN";
        var book=java.util.regex.Pattern.compile("^Enchanted Book \\((.+)\\)$").matcher(name);
        if(book.matches())return enchantId(book.group(1));
        if(name.endsWith(" Essence")){
            String type=name.substring(0,name.length()-8).trim();
            if(!type.isEmpty()&&type.indexOf(' ')<0)return "ESSENCE_"+type.toUpperCase(Locale.ROOT);
        }
        String found=items.byName().get(name.toLowerCase(Locale.ROOT));
        if(found!=null&&!found.isEmpty())return found;
        String enchant=enchantId(name);
        if(enchant!=null&&prices.bazaar().containsKey(bazaarKey(enchant)))return enchant;
        return null;
    }
    /** "Ice Cold I" → ICE_COLD;1 (also "Ultimate Wise V" → ULTIMATE_WISE;5). */
    static String enchantId(String text){
        var m=java.util.regex.Pattern.compile("^(.+?) ([IVXLC]+|\\d+)$").matcher(text.trim());
        if(!m.matches())return null;
        int level=m.group(2).matches("\\d+")?Integer.parseInt(m.group(2)):SkyText.roman(m.group(2));
        if(level<=0)return null;
        String base=m.group(1).trim().toUpperCase(Locale.ROOT).replace(' ','_').replace("'","").replace('-','_');
        return base+";"+level;
    }

    /** Coloured display name for a tracker ID (rarity colour, enchantment/pet/rune forms). */
    static String displayName(String id){
        if(id.equals("SKYBLOCK_COIN"))return "§6Coins";
        var i=info(id);
        if(i==null&&id.matches(".+-\\d+"))i=info(id.replaceFirst("-(\\d+)$",":$1"));
        if(i!=null)return SkyText.tierColor(i.tier())+i.name();
        int semi=id.indexOf(';');
        if(semi>0){
            String base=id.substring(0,semi),tail=id.substring(semi+1);
            var b=info(base);
            if(tail.matches("\\d+")&&(bazaarKey(id).startsWith("ENCHANTMENT_")||b==null&&isEnchant(base)))return "§9"+SkyText.title(base)+" "+SkyText.toRoman(Integer.parseInt(tail));
            if(base.endsWith("_RUNE")&&b!=null)return SkyText.tierColor(b.tier())+b.name()+" "+SkyText.toRoman(Integer.parseInt(tail.replaceAll("\\D.*","")));
            if(tail.matches("\\d+(\\+\\d+)?")){
                int tier=Integer.parseInt(tail.replaceAll("\\+.*",""));
                return SkyText.tierColor(SkyText.TIERS[Math.min(tier,SkyText.TIERS.length-1)])+SkyText.title(base);
            }
        }
        if(id.startsWith("ESSENCE_"))return "§d"+SkyText.title(id.substring(8))+" Essence";
        return "§f"+SkyText.title(id);
    }

    // ---------- loading ----------
    private static <T> T parsed(String body,java.util.function.Function<String,T> parser){
        if(body==null)return null;try{return parser.apply(body);}catch(RuntimeException e){return null;}
    }
    private static void loadCache(){
        var bz=parsed(readCache("bazaar.json"),SkyData::parseBazaar);
        var bin=parsed(readCache("bin.json"),SkyData::parseBin);
        if(bz!=null||bin!=null)prices=new Prices(bz==null?Map.of():bz,bin==null?Map.of():bin,1);
        var it=parsed(readCache("items.json"),body->build(body,null,null,null));
        var rf=parsed(readCache("reforgestones.json"),SkyData::parseReforges);
        if(it!=null){items=withReforges(it,rf==null?Map.of():rf);itemVersion++;}
        if(bz!=null||bin!=null)status="Using saved prices until the next refresh.";
    }
    private static Items withReforges(Items it,Map<String,String> rf){
        return new Items(it.byId(),it.byName(),it.slayer(),it.fishing(),rf);
    }
    private static Map<String,String> parseReforges(String body){var result=build(null,null,null,body).reforgeStones();if(result.isEmpty())throw new JsonParseException("Missing reforges");return result;}
    private static void refreshItems(){
        var it=fetch(ITEMS,"items.json",body->build(body,null,null,null));
        var rf=fetch(REFORGES,"reforgestones.json",SkyData::parseReforges);
        if(it!=null||rf!=null){var cur=items;items=withReforges(it==null?cur:it,rf==null?cur.reforgeStones():rf);itemVersion++;}
    }
    private static void refreshPrices(){
        var bz=fetch(BAZAAR,"bazaar.json",SkyData::parseBazaar);
        var bin=fetch(BIN,"bin.json",SkyData::parseBin);
        publishPrices(bz,bin);
        status=(bz!=null&&bin!=null)?"Prices updated "+java.time.LocalTime.now().withNano(0)+".":"Some price sources are unreachable; using the last saved values.";
    }
    static void publishPrices(Map<String,Bazaar> bz,Map<String,Double> bin){
        if(bz==null&&bin==null)return;
        var cur=prices;prices=new Prices(bz==null?cur.bazaar():bz,bin==null?cur.bin():bin,cur.version()+1);
    }
    private static <T> T fetch(String url,String cache,java.util.function.Function<String,T> parser){
        try{var body=download(url,30);return body==null||body.isEmpty()?null:cacheValidated(body,folder().resolve(cache),parser);}
        catch(RuntimeException e){return null;}
    }
    /** Validate before replacing either the disk cache or the published snapshot. Parse once. */
    static <T> T cacheValidated(String body,Path path,java.util.function.Function<String,T> parser){
        T value=parser.apply(body);
        try{
            Files.createDirectories(path.getParent());var tmp=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(tmp,body);Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        }catch(Exception ignored){} // A full/read-only disk must not discard valid network data.
        return value;
    }
    private static String readCache(String name){try{var p=folder().resolve(name);return Files.exists(p)?Files.readString(p):null;}catch(Exception e){return null;}}

    static Map<String,Bazaar> parseBazaar(String body){
        var out=new HashMap<String,Bazaar>();
        var root=JsonParser.parseString(body).getAsJsonObject();
        if(root.has("success")&&!root.get("success").getAsBoolean())throw new JsonParseException("Unsuccessful bazaar response");
        var products=root.getAsJsonObject("products");
        if(products==null||products.isEmpty())throw new JsonParseException("Missing bazaar products");
        if(products!=null)for(var e:products.entrySet()){
            var q=e.getValue().getAsJsonObject().getAsJsonObject("quick_status");if(q==null)continue;
            // Hypixel's buy_summary lists sell offers (what instant buys take from), cheapest first.
            int near=0;var offers=e.getValue().getAsJsonObject().getAsJsonArray("buy_summary");
            if(offers!=null&&!offers.isEmpty()){
                double best=num(offers.get(0).getAsJsonObject(),"pricePerUnit");
                for(var el:offers){var o=el.getAsJsonObject();if(num(o,"pricePerUnit")>best*1.001)break;near+=(int)num(o,"orders");}
            }
            out.put(e.getKey(),new Bazaar(num(q,"buyPrice"),num(q,"sellPrice"),num(q,"buyMovingWeek"),num(q,"sellMovingWeek"),(int)num(q,"buyOrders"),num(q,"buyVolume"),near));
        }
        if(out.isEmpty())throw new JsonParseException("Missing bazaar prices");
        return Map.copyOf(out);
    }
    static Map<String,Double> parseBin(String body){
        var out=new HashMap<String,Double>();
        for(var e:JsonParser.parseString(body).getAsJsonObject().entrySet()){
            if(!e.getValue().isJsonPrimitive()||!e.getValue().getAsJsonPrimitive().isNumber())throw new JsonParseException("Invalid BIN price");
            double price=e.getValue().getAsDouble();if(!Double.isFinite(price)||price<0)throw new JsonParseException("Invalid BIN price");
            out.put(e.getKey(),price);
        }
        if(out.isEmpty())throw new JsonParseException("Missing BIN prices");
        return Map.copyOf(out);
    }
    static Items build(String itemsBody,String slayerBody,String fishingBody,String reforgeBody){
        var byId=new HashMap<String,Info>();var byName=new HashMap<String,String>();
        if(itemsBody!=null){
            var root=JsonParser.parseString(itemsBody).getAsJsonObject();
            if(root.has("success")&&!root.get("success").getAsBoolean())throw new JsonParseException("Unsuccessful item response");
            var arr=root.getAsJsonArray("items");
            if(arr==null||arr.isEmpty())throw new JsonParseException("Missing item list");
            if(arr!=null)for(var el:arr){
                var o=el.getAsJsonObject();String id=str(o,"id");if(id.isEmpty())continue;
                var skin=o.has("skin")&&o.get("skin").isJsonObject()?o.getAsJsonObject("skin"):null;
                var info=new Info(id,str(o,"name"),str(o,"tier"),str(o,"material"),str(o,"item_model"),skin==null?"":str(skin,"value"),skin==null?"":str(skin,"signature"),num(o,"npc_sell_price"),array(o,"gemstone_slots"),array(o,"upgrade_costs"));
                byId.put(id,info);
                String key=SkyText.clean(info.name()).toLowerCase(Locale.ROOT);
                if(!key.isEmpty())byName.merge(key,id,(a,b)->"");
            }
        }
        var slayer=new HashMap<String,Set<String>>();
        if(slayerBody!=null){var s=JsonParser.parseString(slayerBody).getAsJsonObject().getAsJsonObject("slayers");
            if(s!=null)for(var e:s.entrySet()){var set=new HashSet<String>();for(var v:e.getValue().getAsJsonArray())set.add(v.getAsString());slayer.put(e.getKey(),Set.copyOf(set));}}
        var fishing=new HashSet<String>();
        if(fishingBody!=null){var c=JsonParser.parseString(fishingBody).getAsJsonObject().getAsJsonObject("categories");
            if(c!=null)for(var e:c.entrySet())for(var v:e.getValue().getAsJsonArray())fishing.add(v.getAsString());}
        var reforges=new HashMap<String,String>();
        if(reforgeBody!=null){for(var e:JsonParser.parseString(reforgeBody).getAsJsonObject().entrySet()){
            if(!e.getValue().isJsonObject())continue;String name=str(e.getValue().getAsJsonObject(),"reforgeName");
            if(!name.isEmpty())reforges.put(name.toLowerCase(Locale.ROOT),e.getKey());}}
        return new Items(Map.copyOf(byId),Map.copyOf(byName),Map.copyOf(slayer),Set.copyOf(fishing),Map.copyOf(reforges));
    }
    private static JsonArray array(JsonObject o,String k){return o.get(k) instanceof JsonArray a?a:null;}
    private static String str(JsonObject o,String k){var v=o.get(k);return v!=null&&v.isJsonPrimitive()?v.getAsString():"";}
    private static double num(JsonObject o,String k){var v=o.get(k);try{return v!=null&&v.isJsonPrimitive()?v.getAsDouble():0;}catch(RuntimeException e){return 0;}}

    /** Test hook: install fixed data without touching the network or disk. */
    static void install(Prices p,Items i){prices=p;items=i;itemVersion++;}
}
