package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.concurrent.*;

/**
 * Bazaar craft flips: items sold on the bazaar whose ingredients, bought instantly on the bazaar,
 * cost less than the item sells for with a sell offer (after bazaar tax). Recipes come from the
 * NEU repo. They rarely change, so every known recipe (and every item known to have none) is kept in
 * one index file, dm-skydata/flip-recipes.json, read in a single step on later starts. Entries older
 * than a week are re-downloaded quietly in the background while the saved ones stay in use.
 */
final class CraftFlips {
    private CraftFlips(){}
    record Flip(String id,double cost,double sell,double profit,double margin,double week,CraftCost.Recipe recipe,SkyData.Bazaar market) {
        Flip(String id,double cost,double sell,double profit,double margin,double week,CraftCost.Recipe recipe){this(id,cost,sell,profit,margin,week,recipe,null);}
        Competition competition(){return CraftFlips.competition(market);}
    }
    /** How crowded the sell-offer side is: what you compete with when listing the crafted item. */
    enum Competition {
        LOW("Low","§a"),MEDIUM("Medium","§e"),HIGH("High","§c");
        final String label,color;Competition(String label,String color){this.label=label;this.color=color;}
    }
    /** Null when the bazaar data has no order-book details (e.g. an old saved copy). */
    static Competition competition(SkyData.Bazaar b){
        if(b==null||b.offers()<=0&&b.listed()<=0)return null;
        double days=b.daysListed();
        // Tuned on a real bazaar snapshot: roughly half of liquid items rate High, ~7% Low.
        if(days>10||b.offers()>=450||b.nearTop()>=15)return Competition.HIGH;
        if(days<2&&b.offers()<100&&b.nearTop()<=4)return Competition.LOW;
        return Competition.MEDIUM;
    }

    private static volatile List<Flip> flips=List.of();
    record BuildKey(long prices,long recipes,double minWeek,double tax,boolean forge,boolean hideCrowded) {}
    private static volatile BuildKey builtFor;
    private static volatile int loaded,total;
    private static final Deque<String> QUEUE=new ConcurrentLinkedDeque<>();
    // ---- recipe index (worker thread only) ----
    static final String INDEX="flip-recipes.json";
    private static final long FRESH_MS=7L*24*60*60*1000,MISS_RETRY_MS=24L*60*60*1000;
    /** id -> when its recipes were last fetched; MISSES holds ids whose fetch failed (retried daily). */
    private static final Map<String,Long> FETCHED=new HashMap<>();
    private static final Set<String> MISSES=new HashSet<>();
    private static final Set<String> STALE=new HashSet<>();
    private static boolean indexRead;private static int dirty;
    private static ScheduledExecutorService worker;
    private static volatile long wantedAt;

    static List<Flip> flips(){want();return flips;}
    static int loaded(){return loaded;}
    static int total(){return total;}
    static boolean loading(){return total==0||loaded<total;}

    /** Flips are only worked out while something shows them (bazaar open, page open). */
    static synchronized void want(){
        wantedAt=System.currentTimeMillis();
        if(worker!=null)return;
        worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"DM craft flips");t.setDaemon(true);t.setPriority(Thread.MIN_PRIORITY);return t;});
        worker.scheduleWithFixedDelay(CraftFlips::step,500,400,TimeUnit.MILLISECONDS);
    }
    static synchronized void stop(){if(worker!=null){worker.shutdownNow();worker=null;}}

    private static void step(){
        try{
            if(System.currentTimeMillis()-wantedAt>120_000)return; // nothing has shown flips for 2 minutes
            var bazaar=SkyData.prices().bazaar();
            if(bazaar.isEmpty())return;
            if(!indexRead){indexRead=true;readIndex(SkyData.folder().resolve(INDEX));}
            if(total!=bazaar.size())plan(bazaar.keySet(),System.currentTimeMillis());
            // Unknown items first (disk: 40 per step, network: 1 per step), then quiet refreshes of week-old ones.
            long now=System.currentTimeMillis();
            for(int i=0;i<40&&!QUEUE.isEmpty();i++){
                String id=QUEUE.poll();
                if(STALE.remove(id)){
                    var result=CraftCost.refresh(id);
                    if(result==CraftCost.LoadResult.FAILED||result==CraftCost.LoadResult.DEFERRED){STALE.add(id);QUEUE.addFirst(id);break;}
                    record(id,now);break;
                }
                if(CraftCost.cached(id)!=null&&FETCHED.containsKey(id)){loaded++;continue;}
                var result=CraftCost.loadNow(id);
                if(result==CraftCost.LoadResult.FAILED||result==CraftCost.LoadResult.DEFERRED){QUEUE.addFirst(id);break;}
                record(id,now);loaded++;
                if(result==CraftCost.LoadResult.LOADED)break;
            }
            if(dirty>=50||dirty>0&&QUEUE.isEmpty()){writeIndex(SkyData.folder().resolve(INDEX));dirty=0;}
            var s=settings();var v=new BuildKey(SkyData.prices().version(),CraftCost.version(),s.flipMinWeek,s.flipTax,s.flipForge,s.flipHideCrowded);
            boolean inputsChanged=builtFor==null||v.prices()!=builtFor.prices()||v.minWeek()!=builtFor.minWeek()||v.tax()!=builtFor.tax()||v.forge()!=builtFor.forge()||v.hideCrowded()!=builtFor.hideCrowded();
            if(!v.equals(builtFor)&&(inputsChanged||QUEUE.isEmpty()||loaded>=total||loaded%200<40)){flips=compute(bazaar);builtFor=v;}
        }catch(RuntimeException ignored){}
    }
    /** Queues items with no saved recipes, then (after them) saved entries due a refresh. */
    static void plan(Collection<String> ids,long now){
        QUEUE.clear();STALE.clear();var sorted=new ArrayList<>(ids);Collections.sort(sorted);
        var refresh=new ArrayList<String>();int known=0;
        for(String id:sorted){
            Long at=FETCHED.get(id);
            if(at==null||MISSES.contains(id)&&now-at>MISS_RETRY_MS){QUEUE.add(id);continue;}
            known++;
            if(!MISSES.contains(id)&&now-at>FRESH_MS){refresh.add(id);STALE.add(id);}
        }
        QUEUE.addAll(refresh);
        total=sorted.size();loaded=known;
    }
    private static void record(String id,long now){
        FETCHED.put(id,now);if(CraftCost.cached(id)==null)MISSES.add(id);else MISSES.remove(id);dirty++;
    }
    /** Reads the index and installs its recipes in one go. Missing or damaged files are simply ignored. */
    static void readIndex(java.nio.file.Path path){
        try{
            if(!java.nio.file.Files.exists(path))return;
            var root=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(path)).getAsJsonObject();
            var items=root.getAsJsonObject("items");if(items==null)return;
            var all=new HashMap<String,List<CraftCost.Recipe>>();
            for(var e:items.entrySet()){
                var o=e.getValue().getAsJsonObject();long t=o.get("t").getAsLong();
                if(!o.has("r")||o.get("r").isJsonNull()){FETCHED.put(e.getKey(),t);MISSES.add(e.getKey());continue;}
                var list=new ArrayList<CraftCost.Recipe>();
                for(var re:o.getAsJsonArray("r")){
                    var r=re.getAsJsonObject();var inputs=new ArrayList<CraftCost.Input>();
                    for(var in:r.getAsJsonArray("i")){var a=in.getAsJsonArray();inputs.add(new CraftCost.Input(a.get(0).getAsString(),a.get(1).getAsLong()));}
                    list.add(new CraftCost.Recipe(List.copyOf(inputs),r.get("c").getAsInt(),r.get("f").getAsBoolean()));
                }
                all.put(e.getKey(),list);FETCHED.put(e.getKey(),t);
            }
            CraftCost.installAll(all);
        }catch(Exception ignored){FETCHED.clear();MISSES.clear();}
    }
    /** Writes every fetched item's recipes (or a failed-fetch marker) atomically. */
    static void writeIndex(java.nio.file.Path path){
        try{
            var items=new com.google.gson.JsonObject();
            for(var e:new TreeMap<>(FETCHED).entrySet()){
                var o=new com.google.gson.JsonObject();o.addProperty("t",e.getValue());
                var recipes=CraftCost.cached(e.getKey());
                if(recipes==null||MISSES.contains(e.getKey()))o.add("r",com.google.gson.JsonNull.INSTANCE);
                else{
                    var arr=new com.google.gson.JsonArray();
                    for(var r:recipes){
                        var ro=new com.google.gson.JsonObject();var ins=new com.google.gson.JsonArray();
                        for(var in:r.inputs()){var a=new com.google.gson.JsonArray();a.add(in.id());a.add(in.amount());ins.add(a);}
                        ro.add("i",ins);ro.addProperty("c",r.count());ro.addProperty("f",r.forge());arr.add(ro);
                    }
                    o.add("r",arr);
                }
                items.add(e.getKey(),o);
            }
            var root=new com.google.gson.JsonObject();root.addProperty("v",1);root.add("items",items);
            java.nio.file.Files.createDirectories(path.getParent());
            var tmp=path.resolveSibling(path.getFileName()+".tmp");
            java.nio.file.Files.writeString(tmp,root.toString());
            java.nio.file.Files.move(tmp,path,java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        }catch(Exception ignored){}
    }
    /** Test hook: mark an item as fetched at a given time (its recipes, if any, come from CraftCost). */
    static void markFetchedForTests(String id,long at){record(id,at);}
    /** Test hook: forget the in-memory index. */
    static void resetIndexForTests(){FETCHED.clear();MISSES.clear();STALE.clear();QUEUE.clear();indexRead=false;dirty=0;total=0;loaded=0;}

    private static EconomyTools.Settings settings(){return EconomyTools.settings();}

    static List<Flip> compute(Map<String,SkyData.Bazaar> bazaar){
        var s=settings();double keep=1-s.flipTax/100;
        var out=new ArrayList<Flip>();
        for(var e:bazaar.entrySet()){
            var b=e.getValue();if(b.buy()<=0||b.buyWeek()<s.flipMinWeek)continue;
            if(s.flipHideCrowded&&competition(b)==Competition.HIGH)continue;
            var recipes=CraftCost.cached(e.getKey());if(recipes==null||recipes.isEmpty())continue;
            Flip best=null;
            for(var r:recipes){
                if(r.forge()&&!s.flipForge)continue;
                double cost=0;boolean ok=true;
                for(var in:r.inputs()){
                    if(in.id().equals("SKYBLOCK_COIN")){cost+=in.amount();continue;}
                    if(in.id().equals(e.getKey())){ok=false;break;}
                    var ib=bazaar.get(SkyData.bazaarKey(in.id()));
                    if(ib==null||ib.buy()<=0){ok=false;break;}
                    cost+=ib.buy()*in.amount();
                }
                if(!ok||cost<=0)continue;
                cost/=r.count();
                double sell=b.buy()*keep,profit=sell-cost;
                if(profit<=0)continue;
                if(best==null||profit>best.profit())best=new Flip(e.getKey(),cost,sell,profit,profit/cost,b.buyWeek(),r,b);
            }
            if(best!=null&&best.margin()>=0.01)out.add(best);
        }
        out.sort((a,c)->Double.compare(c.profit(),a.profit()));
        return List.copyOf(out.subList(0,Math.min(60,out.size())));
    }

    static List<String> competitionLines(SkyData.Bazaar b){
        var c=competition(b);if(c==null)return List.of("§8Competition: waiting for fresh bazaar data");
        double days=b.daysListed();
        return List.of("§7Competition "+c.color+c.label+" §8· "+SkyText.grouped(b.offers())+" sell offers, "+b.nearTop()+" within 0.1% of the best",
            "§8 "+SkyText.coins(b.listed())+" listed ahead of you ≈ "+(Double.isInfinite(days)?"no recent sales":days<0.1?"under 3 hours":String.format(Locale.ROOT,"%.1f days",days))+" of sales");
    }
    /** Short marker for the panel and list: coloured competition letter. */
    static String competitionTag(Flip f){var c=f.competition();return c==null?"":" "+c.color+c.label.charAt(0);}
    static String name(String id){return SkyText.clean(SkyData.displayName(id));}
    static List<String> detail(Flip f){
        var out=new ArrayList<String>();
        out.add("§6"+name(f.id())+(f.recipe().count()>1?" §8(makes "+f.recipe().count()+")":"")+(f.recipe().forge()?" §8· forge":""));
        out.add("§7Ingredients (instant buy):");
        var bazaar=SkyData.prices().bazaar();
        for(var in:f.recipe().inputs()){
            var ib=bazaar.get(SkyData.bazaarKey(in.id()));double unit=in.id().equals("SKYBLOCK_COIN")?1:ib==null?0:ib.buy();
            out.add("§8 "+SkyText.grouped(in.amount())+"× §f"+name(in.id())+" §6"+SkyText.coins(unit*in.amount()));
        }
        out.add("§7Cost each §c"+SkyText.coins(f.cost())+" §7· sells §a"+SkyText.coins(f.sell())+" §8after "+settings().flipTax+"% tax");
        out.add("§7Profit §a+"+SkyText.coins(f.profit())+" §7each §8("+Math.round(f.margin()*100)+"%)");
        out.add("§7Sells §f"+SkyText.coins(f.week())+"/week §8(about "+SkyText.coins(f.week()/7)+" a day, instant buys)");
        out.addAll(competitionLines(f.market()));
        out.add("");out.add("§bClick to search it on the bazaar");
        return out;
    }

    // ---- panel beside the bazaar menu ----
    private static int[] panel=null;
    private static List<Flip> shown=List.of();
    static boolean bazaarMenu(String title){return title.startsWith("Bazaar")||title.contains("➜")&&title.contains("Bazaar");}

    static void drawPanel(GuiGraphicsExtractor g,Font font,int left,int right,int top,int w,int h,int mx,int my){
        panel=null;
        var list=flips();var st=settings();
        shown=list.subList(0,Math.min(st.flipRows,list.size()));
        var rows=new ArrayList<String[]>();
        rows.add(new String[]{"§6§lCraft flips","§8per craft"});
        if(shown.isEmpty())rows.add(new String[]{loading()?"§8Loading recipes "+loaded+"/"+Math.max(total,loaded)+"…":"§8No flips above your limits.",""});
        for(var f:shown)rows.add(new String[]{"§f"+name(f.id()),"§a+"+SkyText.coins(f.profit())+" §8"+Math.round(f.margin()*100)+"% §7"+SkyText.coins(f.week())+"/wk"+competitionTag(f)});
        if(!shown.isEmpty()&&loading())rows.add(new String[]{"§8recipes "+loaded+"/"+total+"…",""});
        int[] size=ItemValueScreens.size(font,rows);
        int spaceRight=w-right-8,spaceLeft=left-8;
        boolean useRight=spaceRight>=Math.min(size[0],spaceLeft)||spaceRight>=size[0];
        float scale=Math.max(0.5f,Math.min(1f,Math.min((float)Math.max(60,useRight?spaceRight:spaceLeft)/size[0],(float)(h-8)/size[1])));
        int sw=Math.round(size[0]*scale),sh=Math.round(size[1]*scale);
        int x=useRight?Math.min(w-sw-2,right+6):Math.max(2,left-6-sw),y=Math.max(4,Math.min(h-sh-4,top));
        ItemValueScreens.drawPanel(g,font,rows,x,y,scale);
        panel=new int[]{x,y,sw,sh,Math.round(scale*1000)};
        int row=rowAt(mx,my);
        if(row>=0){
            int ry=y+Math.round((4+(row+1)*10-1)*scale);
            g.fill(x+1,ry,x+sw-1,ry+Math.round(10*scale),0x33FFFFFF);
            var tip=new ArrayList<Component>();for(String l:detail(shown.get(row)))tip.add(Component.literal(l));
            g.setComponentTooltipForNextFrame(font,tip,mx,my);
        }
    }
    /** Index into the shown flips under the mouse, or -1. */
    static int rowAt(double mx,double my){
        var p=panel;if(p==null||mx<p[0]||mx>p[0]+p[2]||my<p[1]||my>p[1]+p[3])return -1;
        float scale=p[4]/1000f;int line=(int)Math.floor(((my-p[1])/scale-4)/10)-1;
        return line>=0&&line<shown.size()?line:-1;
    }
    static boolean click(double mx,double my){
        int row=rowAt(mx,my);if(row<0)return false;
        var mc=Minecraft.getInstance();
        if(mc.player!=null&&mc.player.connection!=null)mc.player.connection.sendCommand("bz "+name(shown.get(row).id()));
        return true;
    }
    static void hidePanel(){panel=null;}
}
