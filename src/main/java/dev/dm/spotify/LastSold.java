package dev.dm.spotify;

import com.google.gson.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

/**
 * Price of the most recent sale, for items with no current bazaar order or BIN listing.
 * Looked up on demand from Coflnet's public sale history (bazaar or auction), one request at a
 * time in the background, and cached on disk: 3 hours for a price, 24 hours for "never sold".
 */
final class LastSold {
    private LastSold(){}
    record Sale(double buy,double sell,long soldAt,long fetchedAt) {
        double price(SkyData.Source s){double a=s==SkyData.Source.INSTANT_BUY?buy:sell,b=s==SkyData.Source.INSTANT_BUY?sell:buy;return a>0?a:Math.max(0,b);}
    }
    static final long FOUND_MS=3*3600_000L,MISSING_MS=24*3600_000L,GAP_MS=1_500;
    private static final Map<String,Sale> CACHE=new ConcurrentHashMap<>();
    private static final Set<String> QUEUE=Collections.synchronizedSet(new LinkedHashSet<>());
    private static final RequestBackoff RETRY=new RequestBackoff();
    private static volatile long version;
    private static volatile boolean dirty;
    private static ScheduledExecutorService worker;

    static long version(){return version;}
    static long retryVersion(long now){return RETRY.revision(now);}
    private static Path file(){return SkyData.folder().resolve("last-sold.json");}

    static synchronized void start(){
        if(worker!=null)return;
        worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"DM last sold");t.setDaemon(true);t.setPriority(Thread.MIN_PRIORITY);return t;});
        worker.execute(LastSold::load);
        worker.scheduleWithFixedDelay(LastSold::step,3_000,GAP_MS,TimeUnit.MILLISECONDS);
        worker.scheduleWithFixedDelay(LastSold::save,60_000,60_000,TimeUnit.MILLISECONDS);
    }
    static synchronized void stop(){if(worker!=null){save();worker.shutdownNow();worker=null;}}

    /** The last sale price for this id (bazaar key or item id), or 0 while unknown; queues a lookup if stale. */
    static double price(String key,SkyData.Source source){
        var s=CACHE.get(key);long now=System.currentTimeMillis();
        if(s==null||now-s.fetchedAt()>(s.soldAt()>0?FOUND_MS:MISSING_MS)){if(worker!=null&&lookupable(key)&&RETRY.ready(key,now))QUEUE.add(key);}
        return s==null?0:s.price(source);
    }
    static Sale sale(String key){return CACHE.get(key);}
    static boolean lookupable(String key){return !key.isEmpty()&&key.indexOf(';')<0&&key.indexOf(':')<0&&!key.equals("SKYBLOCK_COIN");}

    private static void step(){
        String key;
        synchronized(QUEUE){var it=QUEUE.iterator();if(!it.hasNext())return;key=it.next();it.remove();}
        lookup(key,SkyData.prices().bazaar().containsKey(key),System.currentTimeMillis(),SkyData::download);
    }
    static void lookup(String key,boolean bazaar,long now,java.util.function.Function<String,String> download){
        var cur=CACHE.get(key);
        if(cur!=null&&now-cur.fetchedAt()<(cur.soldAt()>0?FOUND_MS:MISSING_MS))return;
        if(!RETRY.ready(key,now))return;
        Sale sale;
        if(bazaar)sale=parseBazaar(download.apply("https://sky.coflnet.com/api/bazaar/"+key+"/history/week"),now);
        else{
            sale=parseAuction(download.apply("https://sky.coflnet.com/api/item/price/"+key+"/history/week"),now);
            if(sale!=null&&sale.soldAt()==0)sale=parseAuction(download.apply("https://sky.coflnet.com/api/item/price/"+key+"/history/month"),now);
        }
        if(sale==null){RETRY.failed(key,now);return;}
        RETRY.succeeded(key);
        CACHE.put(key,sale);dirty=true;version++;
    }

    /** Hourly sale buckets; the newest with sales gives its average. "" (unknown item) counts as never sold. */
    static Sale parseAuction(String body,long now){
        if(body==null)return null;
        long best=0;double price=0;
        try{
            var el=JsonParser.parseString(body.isEmpty()?"[]":body);
            if(!el.isJsonArray())return null;
            for(var e:el.getAsJsonArray()){
                var o=e.getAsJsonObject();if(o.has("volume")&&o.get("volume").getAsDouble()<=0)continue;
                if(!o.has("avg")||!o.has("time"))return null;
                double avg=o.get("avg").getAsDouble();long t=time(o,"time");
                if(!Double.isFinite(avg)||avg<0||t<=0)return null;
                if(avg>0&&t>best){best=t;price=avg;}
            }
        }catch(RuntimeException e){return null;}
        return new Sale(price,price,best,now);
    }
    static Sale parseBazaar(String body,long now){
        if(body==null)return null;
        long best=0;double buy=0,sell=0;
        try{
            var el=JsonParser.parseString(body.isEmpty()?"[]":body);
            if(!el.isJsonArray())return null;
            for(var e:el.getAsJsonArray()){
                var o=e.getAsJsonObject();if(!o.has("timestamp")||!o.has("buy")&&!o.has("sell"))return null;
                double b=num(o,"buy"),s=num(o,"sell");long t=time(o,"timestamp");
                if(!Double.isFinite(b)||!Double.isFinite(s)||b<0||s<0||t<=0)return null;
                if((b>0||s>0)&&t>best){best=t;buy=b;sell=s;}
            }
        }catch(RuntimeException e){return null;}
        return new Sale(buy,sell,best,now);
    }
    private static double num(JsonObject o,String k){var e=o.get(k);return e==null||e.isJsonNull()?0:e.getAsDouble();}
    private static long time(JsonObject o,String k){
        var e=o.get(k);if(e==null||e.isJsonNull())return 0;
        String s=e.getAsString();if(!s.endsWith("Z")&&!s.matches(".*[+-]\\d\\d:\\d\\d$"))s+="Z";
        try{return Instant.parse(s).toEpochMilli();}catch(RuntimeException ex){return 0;}
    }

    private static void load(){
        try{
            var f=file();if(!Files.exists(f))return;
            var o=JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            for(var e:o.entrySet()){var a=e.getValue().getAsJsonArray();CACHE.put(e.getKey(),new Sale(a.get(0).getAsDouble(),a.get(1).getAsDouble(),a.get(2).getAsLong(),a.get(3).getAsLong()));}
            version++;
        }catch(Exception ignored){}
    }
    private static synchronized void save(){
        if(!dirty)return;dirty=false;
        try{
            var o=new JsonObject();
            for(var e:new TreeMap<>(CACHE).entrySet()){var s=e.getValue();var a=new JsonArray();a.add(s.buy());a.add(s.sell());a.add(s.soldAt());a.add(s.fetchedAt());o.add(e.getKey(),a);}
            var f=file();Files.createDirectories(f.getParent());var tmp=f.resolveSibling(f.getFileName()+".tmp");
            Files.writeString(tmp,o.toString());Files.move(tmp,f,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        }catch(Exception ignored){}
    }
    static String age(long ms){
        long m=Math.max(1,ms/60_000);
        return m<60?m+"m":m<48*60?(m/60)+"h":(m/1440)+"d";
    }
    /** Test hook. */
    static void install(String key,Sale sale){if(sale==null)CACHE.remove(key);else CACHE.put(key,sale);version++;}
}
