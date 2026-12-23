package dev.dm.spotify;

import com.google.gson.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Craft-up cost from the NEU repo's public item recipes (crafting grid and Forge). Each recipe is
 * downloaded the first time an item needs it, cached in config/dm-skydata/recipes for a week, and
 * priced with live prices. Ingredients without a market price are costed from their own recipe,
 * up to three levels deep. The cheapest recipe wins.
 */
final class CraftCost {
    record Input(String id,long amount) {}
    record Recipe(List<Input> inputs,int count,boolean forge) {
        Recipe(List<Input> inputs,int count){this(inputs,count,false);}
    }
    record Line(String id,long amount,double cost) {}
    record Cost(double total,List<Line> lines) {}
    static final String BASE="https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/items/";
    private static final long MAX_AGE=7L*24*60*60*1000;
    private static final Map<String,List<Recipe>> RECIPES=new ConcurrentHashMap<>();
    private static final Set<String> PENDING=ConcurrentHashMap.newKeySet();
    enum LoadResult { CACHED,LOADED,FAILED,DEFERRED }
    private static final RequestBackoff RETRY=new RequestBackoff(),HOST_RETRY=new RequestBackoff();
    private static final java.util.concurrent.atomic.AtomicLong version=new java.util.concurrent.atomic.AtomicLong();
    private CraftCost(){}
    static long version(){return version.get();}
    static long retryVersion(long now){return RETRY.revision(now)+HOST_RETRY.revision(now);}

    /** NEU writes damage values as ID-N; trackers and the bazaar use ID:N. */
    static String neuId(String id){return id.replace(':','-');}
    static String ourId(String neu){return neu.matches(".+-\\d+")&&SkyData.info(neu)==null?neu.replaceFirst("-(\\d+)$",":$1"):neu;}

    static List<Recipe> parse(String body){
        var out=new ArrayList<Recipe>();
        if(body==null||body.isBlank())return out;
        var o=JsonParser.parseString(body).getAsJsonObject();
        if(!o.has("recipe")&&!o.has("recipes")&&!o.has("itemid")&&!o.has("internalname")&&!o.has("displayname")&&!o.has("crafttext"))throw new JsonParseException("Not an item recipe response");
        if(o.has("recipe")&&o.get("recipe").isJsonObject())add(out,o.getAsJsonObject("recipe"),"crafting");
        if(o.has("recipes")&&o.get("recipes").isJsonArray())for(var el:o.getAsJsonArray("recipes")){
            if(!el.isJsonObject())continue;var r=el.getAsJsonObject();
            String type=r.has("type")?r.get("type").getAsString():"crafting";
            if(type.equals("crafting")||type.equals("forge"))add(out,r,type);
        }
        return out;
    }
    private static void add(List<Recipe> out,JsonObject r,String type){
        var inputs=new LinkedHashMap<String,Long>();
        if(type.equals("forge")&&r.has("inputs"))for(var el:r.getAsJsonArray("inputs"))put(inputs,el.getAsString());
        else for(String slot:List.of("A1","A2","A3","B1","B2","B3","C1","C2","C3"))if(r.has(slot))put(inputs,r.get(slot).getAsString());
        if(inputs.isEmpty())return;
        int count=r.has("count")?Math.max(1,r.get("count").getAsInt()):1;
        var list=new ArrayList<Input>();inputs.forEach((k,v)->list.add(new Input(k,v)));
        out.add(new Recipe(List.copyOf(list),count,type.equals("forge")));
    }
    private static void put(Map<String,Long> inputs,String text){
        if(text==null||text.isBlank())return;
        int colon=text.lastIndexOf(':');
        String id=colon>0?text.substring(0,colon):text;long n=1;
        if(colon>0)try{n=Math.round(Double.parseDouble(text.substring(colon+1)));}catch(NumberFormatException e){id=text;}
        if(n>0)inputs.merge(ourId(id),n,Long::sum);
    }

    /** Recipes for an item, or null while they are still being fetched. Empty means none exist. */
    static List<Recipe> recipes(String id){
        var known=RECIPES.get(id);if(known!=null)return known;
        if(RETRY.ready(id,System.currentTimeMillis())&&PENDING.add(id)&&!SkyData.background(()->load(id)))PENDING.remove(id);
        return null;
    }
    /** Known recipes without starting a download, or null. */
    static List<Recipe> cached(String id){return RECIPES.get(id);}
    /** Loads one item's recipes on the calling thread (disk cache first). Distinguishes cached/loaded recipes from temporary failures or deferred retries. */
    static LoadResult loadNow(String id){
        if(RECIPES.containsKey(id))return LoadResult.CACHED;
        if(!RETRY.ready(id,System.currentTimeMillis())||!PENDING.add(id))return LoadResult.DEFERRED;
        return load(id,false);
    }
    /** Downloads an item's recipes again on the calling thread, keeping the known ones if that fails. */
    static LoadResult refresh(String id){return RETRY.ready(id,System.currentTimeMillis())&&PENDING.add(id)?load(id,true):LoadResult.DEFERRED;}
    /** Installs many recipes at once (from the craft-flip index) with one version bump. */
    static void installAll(Map<String,List<Recipe>> all){if(all.isEmpty())return;all.forEach((k,v)->RECIPES.putIfAbsent(k,List.copyOf(v)));version.incrementAndGet();}
    private static void load(String id){load(id,false);}
    private static LoadResult load(String id,boolean force){
        try{
            var path=SkyData.folder().resolve("recipes").resolve(neuId(id).replaceAll("[^A-Za-z0-9_;-]","_")+".json");
            return loadRecipe(id,force,path,SkyData::download,System.currentTimeMillis());
        }finally{PENDING.remove(id);}
    }
    /** Background loader boundary; the same path is exercised with local fixtures in checks. */
    static LoadResult loadRecipe(String id,boolean force,Path path,java.util.function.Function<String,String> download,long now){
        if(!RETRY.ready(id,now))return LoadResult.DEFERRED;
        try{
            List<Recipe> fallback=null;
            if(Files.exists(path))try{fallback=List.copyOf(parse(Files.readString(path)));}catch(Exception ignored){}
            if(!force&&fallback!=null&&now-Files.getLastModifiedTime(path).toMillis()<MAX_AGE){publish(id,fallback);return LoadResult.CACHED;}
            if(!HOST_RETRY.ready("neu",now)){if(fallback!=null)publish(id,fallback);return LoadResult.DEFERRED;}
            String body=download.apply(BASE+URLEncoder.encode(neuId(id),StandardCharsets.UTF_8)+".json");
            if(body==null){if(fallback!=null)publish(id,fallback);failed(id,now);return LoadResult.FAILED;}
            try{
                var recipes=SkyData.cacheValidated(body,path,b->List.copyOf(parse(b)));
                publish(id,recipes);RETRY.succeeded(id);HOST_RETRY.succeeded("neu");return LoadResult.LOADED;
            }catch(RuntimeException e){if(fallback!=null)publish(id,fallback);failed(id,now);return LoadResult.FAILED;}
        }catch(Exception e){failed(id,now);return LoadResult.FAILED;}
    }
    private static void failed(String id,long now){RETRY.failed(id,now);HOST_RETRY.failed("neu",now);}
    private static void publish(String id,List<Recipe> recipes){var old=RECIPES.put(id,recipes);if(!recipes.equals(old))version.incrementAndGet();}

    /** Cheapest craft cost for one item, or null if it has no recipe or is still loading. */
    static Cost of(String id){return of(id,0,new HashSet<>());}
    private static Cost of(String id,int depth,Set<String> path){
        if(depth>3||!path.add(id))return null;
        try{
            var options=recipes(id);if(options==null||options.isEmpty())return null;
            Cost best=null;
            for(var r:options){
                double total=0;var lines=new ArrayList<Line>();boolean complete=true;
                for(var in:r.inputs()){
                    double unit=unit(in.id(),depth,path);
                    if(unit<=0){complete=false;break;}
                    double c=unit*in.amount()/r.count();total+=c;lines.add(new Line(in.id(),in.amount(),c));
                }
                if(!complete)continue;
                if(best==null||total<best.total()){lines.sort((a,b)->Double.compare(b.cost(),a.cost()));best=new Cost(total,List.copyOf(lines));}
            }
            return best;
        }finally{path.remove(id);}
    }
    private static double unit(String id,int depth,Set<String> path){
        if(id.equals("SKYBLOCK_COIN"))return 1;
        double market=SkyData.marketPrice(id,EconomyTools.settings().valueSource);
        if(market>0)return market;
        var sub=of(id,depth+1,path);if(sub!=null)return sub.total();
        return SkyData.npc(id);
    }
    /** Test hook. */
    static void install(String id,List<Recipe> recipes){RECIPES.put(id,List.copyOf(recipes));version.incrementAndGet();}
}
