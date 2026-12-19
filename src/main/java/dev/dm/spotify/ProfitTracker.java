package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/**
 * Generic profit tracker in SkyHanni's data shape ({timesGained,totalAmount,hidden} per item ID,
 * plus named counters), with an all-time and a this-launch session view, active uptime and a HUD.
 * HUD text is rebuilt only when data or prices change (and once a second for the uptime line);
 * the per-frame cost is drawing a few cached strings.
 */
abstract class ProfitTracker {
    static final class Entry { long timesGained,totalAmount; boolean hidden; }
    static final class Data {
        Map<String,Entry> items=new LinkedHashMap<>();
        Map<String,Long> counters=new LinkedHashMap<>();
        long uptimeMs;
        long counter(String k){return counters.getOrDefault(k,0L);}
    }
    static final class Hud { boolean enabled=true,session=true; double x=0.012,y=0.30,scale=1; int shown=10; }
    static final long AFK_MS=60_000;

    final String id,title;
    final Map<String,Data> total=new LinkedHashMap<>(),session=new LinkedHashMap<>();
    Hud hud=new Hud();
    private int width,height;
    private boolean dirty=true;
    private long builtVersion=-1,builtAt,lastDropAt;
    private final Deque<String> recent=new ArrayDeque<>();

    ProfitTracker(String id,String title){this.id=id;this.title=title;}

    // ---- hooks ----
    /** Whether this tracker is in its context right now (counts uptime, shows the HUD). */
    abstract boolean active();
    /** Bucket shown on the HUD; null shows all buckets combined. */
    String displayBucket(){return "";}
    /** Bucket that collects active time. */
    String uptimeBucket(){var b=displayBucket();return b==null?"":b;}
    /** The scoreboard location line ("⏣ Void Sepulture") without its icon, or "". */
    static String area(java.util.List<String> lines){
        for(String l:lines){String s=SkyText.clean(l).trim();if(!s.isEmpty()&&(s.charAt(0)=='⏣'||s.charAt(0)=='ф'))return s.substring(1).trim();}
        return "";
    }
    /** Coins spent (positive number) in this data, e.g. slayer spawn costs, keys, scrap. */
    double costs(Data d){return 0;}
    void counterLines(Data d,List<String> out){}
    String heading(){return "§e§l"+title;}
    /** Corpse loot never raises a big-drop alert, as in SkyHanni. */
    boolean alerts(){return true;}

    // ---- recording ----
    void add(String bucket,String item,long amount,boolean alert,ItemStack stack){
        if(amount<=0||item==null||item.isEmpty())return;
        for(var map:List.of(total,session)){
            var e=map.computeIfAbsent(bucket,k->new Data()).items.computeIfAbsent(item,k->new Entry());
            e.timesGained++;e.totalAmount+=amount;
        }
        lastDropAt=System.currentTimeMillis();
        recent.addFirst("§a+"+(amount>1?SkyText.grouped(amount)+"x ":"")+SkyData.displayName(item));while(recent.size()>3)recent.removeLast();
        changed();
        if(alert&&alerts()&&!item.equals("SKYBLOCK_COIN"))BigDropAlert.consider(item,amount,price(item)*amount,stack);
    }
    void count(String bucket,String counter,long delta){
        if(delta==0)return;
        for(var map:List.of(total,session))map.computeIfAbsent(bucket,k->new Data()).counters.merge(counter,delta,Long::sum);
        changed();
    }
    void uptime(String bucket,long ms){
        for(var map:List.of(total,session))map.computeIfAbsent(bucket,k->new Data()).uptimeMs+=ms;
    }
    void changed(){dirty=true;ProfitTrackers.markDirty();}
    boolean recentlyDropped(long ms){return System.currentTimeMillis()-lastDropAt<ms;}

    void resetSession(){session.clear();recent.clear();changed();}
    void resetAll(){total.clear();session.clear();recent.clear();changed();}
    void toggleHidden(String item){
        for(var map:List.of(total,session))for(var d:map.values()){var e=d.items.get(item);if(e!=null)e.hidden=!e.hidden;}
        changed();
    }

    // ---- values ----
    static double price(String item){return SkyData.trackerPrice(item,ProfitTrackers.settings().trackerSource);}
    Data view(boolean sessionView){
        var map=sessionView?session:total;String b=displayBucket();
        if(b!=null)return map.getOrDefault(b,new Data());
        var merged=new Data();
        for(var d:map.values()){
            for(var e:d.items.entrySet()){var m=merged.items.computeIfAbsent(e.getKey(),k->new Entry());m.timesGained+=e.getValue().timesGained;m.totalAmount+=e.getValue().totalAmount;m.hidden|=e.getValue().hidden;}
            for(var c:d.counters.entrySet())merged.counters.merge(c.getKey(),c.getValue(),Long::sum);
            merged.uptimeMs+=d.uptimeMs;
        }
        return merged;
    }
    double itemValue(Data d){
        double sum=0;boolean exclude=ProfitTrackers.settings().excludeHidden;
        for(var e:d.items.entrySet())if(!(exclude&&e.getValue().hidden))sum+=price(e.getKey())*e.getValue().totalAmount;
        return sum;
    }
    double profit(Data d){return itemValue(d)-costs(d);}

    // ---- HUD ----
    /** One HUD line and what it stands for, so the open-inventory view can hover and click it. */
    enum Kind { HEADING,CONTROLS,ITEM,MORE,COUNTER,PROFIT,OTHER }
    record Row(String text,Kind kind,String item) {}
    static final String[] CONTROLS={"Session","All-time"};
    private List<Row> rows=List.of(),interactiveRows=List.of();
    private int iWidth,iHeight;

    List<String> lines(){return rows(false).stream().map(Row::text).toList();}
    List<Row> rows(boolean interactive){
        long now=System.currentTimeMillis();
        if(dirty||builtVersion!=SkyData.version()||now-builtAt>=1000){
            rows=build(view(hud.session),false);interactiveRows=build(view(hud.session),true);
            dirty=false;builtVersion=SkyData.version();builtAt=now;measure();
        }
        return interactive?interactiveRows:rows;
    }
    List<String> build(Data d){return build(d,false).stream().map(Row::text).toList();}
    List<Row> build(Data d,boolean interactive){
        var out=new ArrayList<Row>();
        out.add(new Row(heading()+(hud.session?" §7(session)":" §7(total)"),Kind.HEADING,null));
        if(interactive)out.add(new Row(controls(),Kind.CONTROLS,null));
        var items=sorted(d);
        int shown=0;
        for(var r:items){
            if(shown>=hud.shown)break;
            var e=r.getValue();
            if(e.hidden&&!interactive)continue;
            double v=price(r.getKey())*e.totalAmount;
            String amount=r.getKey().equals("SKYBLOCK_COIN")?"":"§7"+SkyText.grouped(e.totalAmount)+"x ";
            String text=e.hidden?" §8§m"+SkyText.clean(amount+SkyData.displayName(r.getKey()))+"§r§8 hidden":" "+amount+SkyData.displayName(r.getKey())+"§7: §6"+SkyText.coins(v);
            out.add(new Row(text,Kind.ITEM,r.getKey()));
            shown++;
        }
        if(items.size()>shown)out.add(new Row(" §8"+(items.size()-shown)+" more items",Kind.MORE,null));
        var counters=new ArrayList<String>();counterLines(d,counters);
        for(String c:counters)out.add(new Row(c,Kind.COUNTER,null));
        double profit=profit(d);
        out.add(new Row("§eTotal Profit: "+(profit>=0?"§6+":"§c")+SkyText.coins(profit),Kind.PROFIT,null));
        if(ProfitTrackers.settings().profitPerHour&&d.uptimeMs>=60_000)out.add(new Row("§7Profit/h: §6"+SkyText.coins(profit/(d.uptimeMs/3_600_000.0)),Kind.PROFIT,null));
        if(ProfitTrackers.settings().showUptime)out.add(new Row("§7Uptime: §b"+SkyText.duration(d.uptimeMs),Kind.PROFIT,null));
        if(ProfitTrackers.settings().recentDrops&&!recent.isEmpty()&&recentlyDropped(10_000)){out.add(new Row("§7Recent:",Kind.OTHER,null));for(var r:recent)out.add(new Row(" "+r,Kind.OTHER,null));}
        return List.copyOf(out);
    }
    List<Map.Entry<String,Entry>> sorted(Data d){
        var items=new ArrayList<Map.Entry<String,Entry>>(d.items.entrySet());
        items.sort((a,b)->Double.compare(price(b.getKey())*b.getValue().totalAmount,price(a.getKey())*a.getValue().totalAmount));
        return items;
    }
    String controls(){
        return " §8["+(hud.session?"§a":"§7")+CONTROLS[0]+"§8] ["+(hud.session?"§7":"§a")+CONTROLS[1]+"§8]";
    }
    /** Which control word (0 session, 1 all-time) sits at this x inside the controls row, or -1. */
    static int control(int x,java.util.function.ToIntFunction<String> width){
        int pos=width.applyAsInt(" [");
        for(int i=0;i<CONTROLS.length;i++){
            int w=width.applyAsInt(CONTROLS[i]);
            if(x>=pos-3&&x<pos+w+3)return i;
            pos+=w+width.applyAsInt("] [");
        }
        return -1;
    }
    private void measure(){
        var mc=Minecraft.getInstance();if(mc==null||mc.font==null)return;var font=mc.font;
        int w=0;for(var l:rows)w=Math.max(w,font.width(l.text()));width=w+6;height=rows.size()*10+4;
        w=0;for(var l:interactiveRows)w=Math.max(w,font.width(l.text()));iWidth=w+6;iHeight=interactiveRows.size()*10+4;
    }
    boolean showHud(){return hud.enabled&&(active()||recentlyDropped(3_000));}
    void drawHud(GuiGraphicsExtractor g){
        if(!showHud())return;
        var mc=Minecraft.getInstance();if(mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
        if(mc.options.keyPlayerList.isDown())return; // the Tab player list sits on top of where trackers usually are
        draw(g,g.guiWidth(),g.guiHeight());
    }
    void draw(GuiGraphicsExtractor g,int screenW,int screenH){draw(g,screenW,screenH,false,-1);}
    void draw(GuiGraphicsExtractor g,int screenW,int screenH,boolean interactive,int hovered){
        var ls=rows(interactive);var font=Minecraft.getInstance().font;var pose=g.pose();
        int[] b=bounds(screenW,screenH,interactive);
        int w=interactive?iWidth:width,h=interactive?iHeight:height;
        pose.pushMatrix();pose.translate(b[0],b[1]);pose.scale((float)hud.scale,(float)hud.scale);
        g.fill(0,0,w,h,interactive?0x99000000:0x66000000);
        if(hovered>=0&&hovered<ls.size()&&ls.get(hovered).kind()!=Kind.HEADING&&ls.get(hovered).kind()!=Kind.CONTROLS)g.fill(1,2+hovered*10,w-1,12+hovered*10,0x33FFFFFF);
        for(int i=0;i<ls.size();i++)g.text(font,ls.get(i).text(),3,3+i*10,0xFFFFFFFF);
        String each=interactive&&hovered>=0&&hovered<ls.size()?eachText(ls.get(hovered)):null;
        if(each!=null){
            int x=3+font.width(ls.get(hovered).text())+3,y=3+hovered*10;float s=0.75f;
            int end=x+(int)Math.ceil(font.width(each)*s)+2;
            if(end>w)g.fill(w,y-1,end,y+9,0x99000000);
            pose.pushMatrix();pose.translate(x,y+2);pose.scale(s,s);g.text(font,each,0,0,0xFFFFFFFF);pose.popMatrix();
        }
        pose.popMatrix();
    }
    /** "(100M each)" for a hovered item row with more than one, else null. */
    String eachText(Row row){
        if(row.kind()!=Kind.ITEM||row.item()==null||row.item().equals("SKYBLOCK_COIN"))return null;
        var e=view(hud.session).items.get(row.item());
        if(e==null||e.hidden||e.totalAmount<=1)return null;
        double p=price(row.item());return p>0?"§7("+SkyText.coins(p)+" each)":null;
    }
    int[] bounds(int w,int h){return bounds(w,h,false);}
    int[] bounds(int w,int h,boolean interactive){
        rows(interactive);
        int bw=(int)Math.ceil((interactive?iWidth:width)*hud.scale),bh=(int)Math.ceil((interactive?iHeight:height)*hud.scale);
        int x=(int)Math.max(0,Math.min(hud.x*w,w-bw)),y=(int)Math.max(0,Math.min(hud.y*h,h-bh));
        return new int[]{x,y,bw,bh};
    }
    /** Row index under a screen point in the interactive view, or -1; also returns the local x via out[0]. */
    int rowAt(double mx,double my,int screenW,int screenH,int[] localX){
        var b=bounds(screenW,screenH,true);
        if(mx<b[0]||my<b[1]||mx>=b[0]+b[2]||my>=b[1]+b[3])return -1;
        double lx=(mx-b[0])/hud.scale,ly=(my-b[1])/hud.scale;
        int i=(int)Math.floor((ly-2)/10);
        if(localX!=null)localX[0]=(int)lx-3;
        return i>=0&&i<rows(true).size()?i:-1;
    }
    // ---- hover details and clipboard (open inventory or chat) ----
    /** Tracker-specific hover lines for an item (slayer: drop luck). */
    List<String> itemExtra(String id,Data session,Data all){return List.of();}
    List<String> tooltip(Row row){
        var ses=view(true);var all=view(false);
        var out=new ArrayList<String>();
        switch(row.kind()){
            case ITEM->{
                String id=row.item();double each=price(id);
                var se=ses.items.get(id);var ae=all.items.get(id);
                out.add(SkyData.displayName(id));
                out.add("§7Price each: §6"+SkyText.coins(each)+" §8("+(ProfitTrackers.settings().trackerSource==SkyData.Source.INSTANT_BUY?"instant buy":"instant sell")+")");
                out.add("");
                out.add("§eThis session");
                out.add(itemLine(se,each,itemValue(ses)));
                out.add("§eAll-time");
                out.add(itemLine(ae,each,itemValue(all)));
                var extra=itemExtra(id,ses,all);if(!extra.isEmpty()){out.add("");out.addAll(extra);}
                out.add("");
                boolean hidden=ae!=null&&ae.hidden;
                out.add("§bRight-click to copy this line");
                out.add(hidden?"§aClick to show this item again":"§cClick to hide this item");
            }
            case MORE->{out.add("§7More items are recorded than shown.");out.add("§7Raise §fItems shown§7 on this tracker's /dm page.");}
            case HEADING,CONTROLS->{
                out.add(heading());
                out.add("§7Session: since you launched Minecraft.");
                out.add("§7All-time: everything recorded, including imports.");
                out.add("");out.add("§eSession§7/§eAll-time§7 switch the view. Right-click any line to copy it.");
            }
            default->{
                out.add("§eThis session");summary(ses,out);
                out.add("");
                out.add("§eAll-time");summary(all,out);
                out.add("");out.add("§bRight-click to copy this line");
            }
        }
        return out;
    }
    private static String itemLine(Entry e,double each,double totalValue){
        if(e==null||e.totalAmount<=0)return " §8none yet";
        double v=each*e.totalAmount;
        String share=totalValue>0?" §8("+Math.round(v/totalValue*100)+"% of drops)":"";
        return " §f"+SkyText.grouped(e.totalAmount)+"x §7in §f"+SkyText.grouped(e.timesGained)+"§7 drops · §6"+SkyText.coins(v)+share;
    }
    private void summary(Data d,List<String> out){
        double profit=profit(d);
        out.add(" §7Items: §6"+SkyText.coins(itemValue(d))+(costs(d)>0?" §7Costs: §c-"+SkyText.coins(costs(d)):""));
        out.add(" §7Profit: "+(profit>=0?"§6+":"§c")+SkyText.coins(profit)+(d.uptimeMs>=60_000?" §7· §6"+SkyText.coins(profit/(d.uptimeMs/3_600_000.0))+"/h":""));
        out.add(" §7Uptime: §b"+SkyText.duration(d.uptimeMs));
        var counters=new ArrayList<String>();counterLines(d,counters);
        for(String c:counters)out.add(" "+c);
    }
    /** "Judgement Core x11 1B"; coins read "Coins 1.23M". */
    static String itemText(String id,long amount){
        String name=SkyText.clean(SkyData.displayName(id));
        return id.equals("SKYBLOCK_COIN")?name+" "+SkyText.coins(amount):name+" x"+SkyText.grouped(amount)+" "+SkyText.coins(price(id)*amount);
    }
    /** Click on a row in the interactive view. Returns text to copy, or null. */
    String click(Row row,int localX,boolean right,java.util.function.ToIntFunction<String> width){
        switch(row.kind()){
            case CONTROLS->{
                int c=control(localX,width);
                if(c==0&&!hud.session){hud.session=true;changed();ProfitTrackers.save();}
                else if(c==1&&hud.session){hud.session=false;changed();ProfitTrackers.save();}
            }
            case ITEM->{
                if(!right){toggleHidden(row.item());ProfitTrackers.save();return null;}
                var e=view(hud.session).items.get(row.item());return e==null?null:itemText(row.item(),e.totalAmount);
            }
            case HEADING->{return null;}
            default->{if(!right)return null;String text=SkyText.clean(row.text()).strip();return text.isEmpty()?null:text;}
        }
        return null;
    }
    HudStudio.Model model(DmHome.Category section){
        var self=this;
        return new HudStudio.Model(){
            public String title(){return self.title;}
            public int[] bounds(int w,int h){return self.bounds(w,h);}
            public void moveTo(double l,double t,int w,int h){var b=self.bounds(w,h);hud.x=Math.max(0,Math.min(l,w-b[2]))/Math.max(1,w);hud.y=Math.max(0,Math.min(t,h-b[3]))/Math.max(1,h);}
            public double scale(){return hud.scale;}
            public void scale(double v){hud.scale=Math.max(0.5,Math.min(3,v));dirty=true;}
            public boolean canCenterX(){return false;}
            public boolean centerX(){return false;}
            public void centerX(boolean on,int w,int h){}
            public void reset(){hud.x=0.012;hud.y=0.30;hud.scale=1;}
            public void draw(GuiGraphicsExtractor g){self.draw(g,g.guiWidth(),g.guiHeight());}
            public void save(){ProfitTrackers.save();}
            public java.util.function.BooleanSupplier enabled(){return ()->hud.enabled;}
            public Runnable toggle(){return ()->{hud.enabled=!hud.enabled;ProfitTrackers.save();};}
        };
    }
}
