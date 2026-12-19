package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

/**
 * Slayer sessions per boss tier: a session runs from the first kill until you switch boss tier or
 * go 10 minutes without a kill. Profit is the change in the tracker's all-time totals over the
 * session, priced when the session ends. Saved in config/dm-slayer-sessions.json.
 */
final class SlayerSessions {
    private SlayerSessions(){}
    static final long IDLE_MS=10*60_000,KILL_GAP_MS=5*60_000;
    static final int KEEP=400;

    static final class Session {
        String bucket;long start,end,activeMs,kills;double profit,costs;
        Map<String,Long> drops=new LinkedHashMap<>();
        long bestKill=-1;
        transient Map<String,Long> startAmounts;transient long startKills,lastKill;transient double startCosts;
        double perHour(){return activeMs>0?profit*3_600_000/activeMs:0;}
    }
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-slayer-sessions.json");}
    private static final Gson JSON=new GsonBuilder().create();
    private static final List<Session> DONE=new ArrayList<>();
    private static final Map<String,Long> BEST=new LinkedHashMap<>();
    private static Session open;
    private static boolean dirty,loaded;

    static synchronized List<Session> done(){ensure();return List.copyOf(DONE);}
    static synchronized Session open(){ensure();return open;}

    /**
     * Called just before the slayer tracker records anything for a bucket (drop, coins, spawn cost,
     * kill): opens a session with a snapshot of the totals as they were, so the first boss counts.
     */
    static synchronized void touch(ProfitTracker tracker,String bucket,long now){
        if(!ProfitTrackers.settings().slayerSessions)return;
        ensure();
        if(bucket.isEmpty())return;
        if(open!=null&&(!open.bucket.equals(bucket)||now-open.lastKill>IDLE_MS))close(tracker,open.lastKill);
        if(open==null){
            var d=tracker.total.get(bucket);
            open=new Session();open.bucket=bucket;open.start=now;open.lastKill=now;
            open.startAmounts=new HashMap<>();
            if(d!=null){open.startKills=d.counter("kills");open.startCosts=d.counter("spawnCost");d.items.forEach((k,e)->open.startAmounts.put(k,e.totalAmount));}
            return;
        }
        open.activeMs+=Math.max(0,Math.min(KILL_GAP_MS,now-open.lastKill));open.lastKill=Math.max(open.lastKill,now);
    }
    /** A boss kill was recorded (after the tracker counted it). */
    static synchronized void kill(ProfitTracker tracker,String bucket,long now){
        if(!ProfitTrackers.settings().slayerSessions)return;
        ensure();
        if(open==null||!open.bucket.equals(bucket))return;
        refresh(tracker,open,now);
        var t=SlayerTimer.peek(bucket);
        if(t!=null&&t.best>0){Long b=BEST.get(bucket);if(b==null||t.best<b){BEST.put(bucket,t.best);dirty=true;}}
    }
    /** Recompute a session's totals from the tracker (prices of now). */
    static void refresh(ProfitTracker tracker,Session s,long now){
        var d=tracker.total.get(s.bucket);if(d==null||s.startAmounts==null)return;
        s.end=now;s.kills=d.counter("kills")-s.startKills;s.costs=d.counter("spawnCost")-s.startCosts;
        double value=0;var drops=new ArrayList<Map.Entry<String,double[]>>();
        for(var e:d.items.entrySet()){
            long delta=e.getValue().totalAmount-s.startAmounts.getOrDefault(e.getKey(),0L);if(delta<=0)continue;
            double v=ProfitTracker.price(e.getKey())*delta;value+=v;drops.add(Map.entry(e.getKey(),new double[]{delta,v}));
        }
        drops.sort((a,b)->Double.compare(b.getValue()[1],a.getValue()[1]));
        s.drops=new LinkedHashMap<>();for(var e:drops.subList(0,Math.min(6,drops.size())))s.drops.put(e.getKey(),(long)e.getValue()[0]);
        s.profit=value-s.costs;
        var t=SlayerTimer.peek(s.bucket);if(t!=null)s.bestKill=t.best;
    }
    static synchronized void tick(ProfitTracker tracker,long now){
        if(open!=null&&now-open.lastKill>IDLE_MS)close(tracker,open.lastKill);
        if(dirty)save();
    }
    static synchronized void closeAll(ProfitTracker tracker){if(open!=null)close(tracker,open.lastKill);save();}
    private static void close(ProfitTracker tracker,long end){
        refresh(tracker,open,end);
        if(open.kills>0){DONE.add(open);while(DONE.size()>KEEP)DONE.removeFirst();}
        open=null;dirty=true;
    }
    static synchronized long best(String bucket){ensure();return BEST.getOrDefault(bucket,-1L);}

    private static void ensure(){
        if(loaded)return;loaded=true;
        try{
            var f=file();if(!Files.exists(f))return;
            var o=JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            if(o.has("sessions"))for(var e:o.getAsJsonArray("sessions"))DONE.add(JSON.fromJson(e,Session.class));
            if(o.has("best"))for(var e:o.getAsJsonObject("best").entrySet()){BEST.put(e.getKey(),e.getValue().getAsLong());SlayerTimer.restoreBest(e.getKey(),e.getValue().getAsLong());}
        }catch(Exception|LinkageError ignored){}
    }
    private static void save(){
        dirty=false;
        try{
            var o=new JsonObject();o.add("sessions",JSON.toJsonTree(DONE));o.add("best",JSON.toJsonTree(BEST));
            var f=file();Files.createDirectories(f.getParent());var tmp=f.resolveSibling(f.getFileName()+".tmp");
            Files.writeString(tmp,o.toString());Files.move(tmp,f,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        }catch(Exception|LinkageError ignored){}
    }
    /** For tests: no file access. */
    static synchronized void resetForTests(){DONE.clear();BEST.clear();open=null;loaded=true;dirty=false;}
}
