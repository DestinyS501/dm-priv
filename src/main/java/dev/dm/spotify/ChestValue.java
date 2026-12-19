package dev.dm.spotify;

import dev.dm.mixin.ContainerScreenAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import java.util.*;

/** Total value of an open chest, backpack, ender chest or vault, with its most valuable items. */
final class ChestValue {
    private ChestValue(){}
    record Line(String id,String name,long count,double value) {}
    record Total(double value,List<Line> top,int counted) {}

    private static AbstractContainerScreen<?> cachedFor;
    private static long cachedAt;
    private static Total cached;

    static boolean storage(String title){
        String t=SkyText.clean(title).toLowerCase(Locale.ROOT);
        if(t.contains("bazaar")||t.contains("auction")||t.contains("shop")||t.contains("menu")||t.contains("sack"))return false;
        return t.contains("chest")||t.contains("backpack")||t.contains("vault");
    }

    static Total total(AbstractContainerScreen<?> screen){
        long now=System.currentTimeMillis();
        if(screen==cachedFor&&cached!=null&&now-cachedAt<500)return cached;
        var byId=new LinkedHashMap<String,double[]>();var names=new HashMap<String,String>();
        double sum=0;int counted=0;
        for(var slot:screen.getMenu().slots){
            if(slot.container instanceof Inventory||!slot.hasItem())continue;
            var stack=slot.getItem();var tag=SkyItems.data(stack);if(tag==null)continue;
            String id=SkyItems.baseId(tag);if(id.isEmpty())continue;
            double unit;try{unit=ItemValueTooltip.unitValue(tag);}catch(RuntimeException e){continue;}
            if(unit<=0)continue;
            double v=unit*stack.getCount();sum+=v;counted++;
            String key=SkyItems.trackerId(tag);
            var acc=byId.computeIfAbsent(key,k->new double[2]);acc[0]+=stack.getCount();acc[1]+=v;
            names.putIfAbsent(key,stack.getHoverName().getString());
        }
        var lines=new ArrayList<Line>();
        byId.forEach((k,a)->lines.add(new Line(k,names.get(k),(long)a[0],a[1])));
        lines.sort((a,b)->Double.compare(b.value(),a.value()));
        cached=new Total(sum,List.copyOf(lines),counted);cachedFor=screen;cachedAt=now;
        return cached;
    }

    static List<String[]> rows(Total t,int top){
        var rows=new ArrayList<String[]>();
        rows.add(new String[]{"§6§lStorage value","§6"+SkyText.coins(t.value())});
        for(var l:t.top().subList(0,Math.min(top,t.top().size())))
            rows.add(new String[]{"§f"+SkyText.clean(l.name())+(l.count()>1?" §8×"+SkyText.grouped(l.count()):""),"§6"+SkyText.coins(l.value())});
        if(t.top().size()>top)rows.add(new String[]{"§8+"+(t.top().size()-top)+" more items",""});
        return rows;
    }

    static void draw(GuiGraphicsExtractor g,Font font,AbstractContainerScreen<?> screen,ContainerScreenAccessor a,int w,int h){
        var st=ProfitTrackers.settings();
        if(!st.chestValue||!storage(screen.getTitle().getString()))return;
        var t=total(screen);if(t.counted()==0)return;
        var rows=rows(t,st.chestTop);
        int[] size=ProfitScreens.size(font,rows);
        int left=a.dm$leftPos(),right=left+a.dm$imageWidth();
        int spaceLeft=left-8,spaceRight=w-right-8;
        boolean useLeft=spaceLeft>=size[0]||spaceLeft>=spaceRight;
        float scale=Math.max(0.5f,Math.min(1f,Math.min((float)Math.max(60,useLeft?spaceLeft:spaceRight)/size[0],(float)(h-8)/size[1])));
        int sw=Math.round(size[0]*scale),sh=Math.round(size[1]*scale);
        int x=useLeft?Math.max(2,left-6-sw):Math.min(w-sw-2,right+6),y=Math.max(4,Math.min(h-sh-4,a.dm$topPos()));
        ProfitScreens.drawPanel(g,font,rows,x,y,scale);
    }
}
