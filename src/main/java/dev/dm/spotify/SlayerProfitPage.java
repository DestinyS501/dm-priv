package dev.dm.spotify;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * /dm slayer profit: one section per slayer with all-time totals per tier, kill times, a profit/hour
 * graph of recent sessions, the session list and rare-drop luck against the wiki's odds.
 */
final class SlayerProfitPage {
    private SlayerProfitPage(){}
    private static SlayerData.Kind selected;
    private static final DateTimeFormatter WHEN=DateTimeFormatter.ofPattern("MMM d HH:mm",Locale.ROOT).withZone(ZoneId.systemDefault());

    static void open(){open(DmHome.Category.SLAYER);}
    static void open(SlayerData.Kind kind){if(kind!=null)selected=kind;open();}
    static void open(DmHome.Category section){
        if(selected==null)selected=defaultKind();
        DmStudio.show(()->new FormPage("Slayer profit","Per slayer: totals, kill times and sessions.",section,(p,w,i)->build(p,w,i)).standalone());
    }
    static SlayerData.Kind defaultKind(){
        String b=SlayerTimer.bucket();
        for(var k:SlayerData.Kind.values())if(b.startsWith(k.boss))return k;
        // Otherwise the slayer with the most recorded kills.
        SlayerData.Kind best=SlayerData.Kind.ENDERMAN;long most=-1;
        for(var k:SlayerData.Kind.values()){long n=0;for(var e:ProfitTrackers.SLAYER.total.entrySet())if(e.getKey().startsWith(k.boss))n+=e.getValue().counter("kills");if(n>most){most=n;best=k;}}
        return best;
    }
    static String shortName(SlayerData.Kind k){return switch(k){case ZOMBIE->"Revenant";case SPIDER->"Tarantula";case WOLF->"Sven";case ENDERMAN->"Voidgloom";case BLAZE->"Inferno";case VAMPIRE->"Riftstalker";};}

    private static void build(FormPage p,DmStudio.Form w,DmStudio.Form i){
        var kinds=SlayerData.Kind.values();
        for(int r=0;r<3;r++){
            var a=kinds[r*2];var b=kinds[r*2+1];
            w.buttons(shortName(a),a==selected?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{selected=a;p.refresh();},
                      shortName(b),b==selected?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{selected=b;p.refresh();});
        }
        var k=selected;var tracker=ProfitTrackers.SLAYER;
        // Buckets for this slayer, highest tier first.
        var buckets=new ArrayList<String>();
        for(var key:tracker.total.keySet())if(key.startsWith(k.boss))buckets.add(key);
        buckets.sort(Comparator.comparingInt((String b)->(int)SlayerDrops.split(b)[1]).reversed());

        w.header(k.boss);
        if(buckets.isEmpty())w.note("No "+k.boss+" kills recorded yet. Kill a boss with the slayer tracker on, or import from SkyHanni.");
        long allKills=0;double allProfit=0;
        for(String b:buckets){
            var d=tracker.total.get(b);long kills=d.counter("kills");
            double profit=tracker.profit(d);allKills+=kills;allProfit+=profit;
            w.note("§f"+tierLabel(b)+"§7: "+SkyText.grouped(kills)+" kills · profit "+money(profit)+(kills>0?" · "+money(profit/kills)+"/boss":""));
        }
        if(buckets.size()>1)w.note("§7All tiers: "+SkyText.grouped(allKills)+" kills · "+money(allProfit));

        w.header("Kill times");
        boolean anyTimes=false;
        for(String b:buckets){
            var t=SlayerTimer.peek(b);long best=Math.max(-1,SlayerSessions.best(b));
            if(t==null&&best<=0)continue;anyTimes=true;
            long bestKill=t!=null&&t.best>0?t.best:best;
            w.note("§f"+tierLabel(b)+"§7: last "+(t==null?"—":SlayerTimer.seconds(t.lastKill))+" · avg "+(t==null?"—":SlayerTimer.seconds(t.avgKill()))
                +" · best §6"+SlayerTimer.seconds(bestKill)+"§7 · quest "+(t==null?"—":SlayerTimer.seconds(t.avgQuest()))+(t!=null&&t.kills>0?" · "+t.kills+" this launch":""));
        }
        if(!anyTimes)w.note("Kill times appear after your first boss this launch (spawn → kill, from the sidebar).");

        var sessions=new ArrayList<SlayerSessions.Session>();
        for(var s:SlayerSessions.done())if(s.bucket.startsWith(k.boss))sessions.add(s);
        var open=SlayerSessions.open();
        if(open!=null&&open.bucket.startsWith(k.boss)){SlayerSessions.refresh(tracker,open,System.currentTimeMillis());}

        w.header("Profit per hour, recent sessions");
        var graph=new ArrayList<SlayerSessions.Session>(sessions.subList(Math.max(0,sessions.size()-24),sessions.size()));
        if(open!=null&&open.bucket.startsWith(k.boss)&&open.kills>0)graph.add(open);
        if(graph.isEmpty())w.note("Sessions are saved from now on: one per sitting at a boss tier, ending after 10 minutes without a kill.");
        else w.custom(70,(g,x,y,width,mx,my)->{
            double max=1;for(var s:graph)max=Math.max(max,Math.abs(s.perHour()));
            int n=graph.size(),gap=2,bw=Math.max(3,Math.min(18,(width-gap*(n-1))/Math.max(1,n)));// a few sessions stay as bars, not one block
            int base=y+56;g.fill(x,base,x+width,base+1,0x44FFFFFF);
            for(int j=0;j<n;j++){
                var s=graph.get(j);int h=(int)Math.round(42*Math.abs(s.perHour())/max);// tallest bar ends below the "top" label
                int bx=x+j*(bw+gap);boolean live=s==open;
                int color=s.perHour()<0?0xFFE06C75:live?0xFF69DCEC:0xFF91E9B0;
                if(s.perHour()>=0)g.fill(bx,base-h,bx+bw,base,color);else g.fill(bx,base+1,bx+bw,Math.min(base+1+h/4,y+69),color);
                if(mx>=bx&&mx<bx+bw&&my>=y&&my<y+70){
                    g.fill(bx,y,bx+bw,base,0x22FFFFFF);
                    DmUi.text(g,DmUi.fit(WHEN.format(Instant.ofEpochMilli(s.start))+" · "+money(s.perHour())+"/h · "+s.kills+" kills",width),x,y+60,DmUi.TEXT);
                }
            }
            DmUi.text(g,"top "+money(max)+"/h",x,y,DmUi.FAINT);
        });

        w.header("Sessions");
        var list=new ArrayList<SlayerSessions.Session>(sessions);
        if(open!=null&&open.bucket.startsWith(k.boss)&&open.kills>0)list.add(open);
        Collections.reverse(list);
        for(var s:list.subList(0,Math.min(15,list.size()))){
            String drops=s.drops.isEmpty()?"":" · "+s.drops.entrySet().stream().limit(2).map(e->SkyText.clean(SkyData.displayName(e.getKey()))+" ×"+e.getValue()).reduce((x1,x2)->x1+", "+x2).orElse("");
            w.note((s==open?"§b● now ":"§7")+WHEN.format(Instant.ofEpochMilli(s.start))+"§7 · "+tierLabel(s.bucket)+" · "+SkyText.duration(s.activeMs)
                +" · "+s.kills+" kills · "+money(s.profit)+" · §e"+money(s.perHour())+"/h§7"+drops);
        }
        if(list.isEmpty())w.note("None yet.");
        if(list.size()>0){
            var bestSession=list.stream().filter(s->s.kills>=5).max(Comparator.comparingDouble(SlayerSessions.Session::perHour)).orElse(null);
            if(bestSession!=null)w.note("§6Best: "+money(bestSession.perHour())+"/h on "+WHEN.format(Instant.ofEpochMilli(bestSession.start))+" ("+bestSession.kills+" kills)");
        }

        w.note("§8Drop luck has its own menu: /dm slayer luck");

        i.header("Magic find");
        var st=ProfitTrackers.settings();
        i.toggle("Read from tab list","Uses the Stats widget's Magic Find line when it is shown.",()->st.magicFindAuto,()->{st.magicFindAuto=!st.magicFindAuto;ProfitTrackers.save();});
        i.slider("Magic find",0,600,1,()->st.magicFind,v->{st.magicFind=Math.round(v);st.magicFindAuto=false;ProfitTrackers.save();},v->String.valueOf(Math.round(v)));
        i.note("Setting it by hand turns off reading from the tab list.");
        i.header("More");
        i.toggle("Record sessions","Saves each sitting at a boss tier for this page. Off stops new sessions; saved ones stay.",()->st.slayerSessions,()->{st.slayerSessions=!st.slayerSessions;ProfitTrackers.save();});
        i.link("Slayer tracker settings",null,null,()->ProfitPages.open(ProfitTrackers.SLAYER,DmHome.Category.SLAYER));
        i.link("Slayer HUD",null,null,SlayerHud::openEditor);
    }
    static String tierLabel(String bucket){var sp=SlayerDrops.split(bucket);return (int)sp[1]>0?"Tier "+SkyText.toRoman((int)sp[1]):bucket;}
    private static String money(double v){return (v<0?"§c-":"§a+")+SkyText.coins(Math.abs(v))+"§7";}
    private static String trim(double v){return String.format(Locale.ROOT,"%.4f",v).replaceAll("0+$","").replaceAll("\\.$","");}
}
