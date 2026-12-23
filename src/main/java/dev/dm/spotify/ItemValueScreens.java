package dev.dm.spotify;

import dev.dm.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Item-price breakdown and Bazaar flip overlays; no profit tracking or inventory-gain scan. */
final class ItemValueScreens {
    private ItemValueScreens(){}

    static void initialize(){
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->{
            if(!(screen instanceof AbstractContainerScreen<?>)&&!(screen instanceof ChatScreen))return;
            ScreenEvents.afterExtract(screen).register((s,g,mx,my,delta)->{try{draw(s,g,mx,my);}catch(RuntimeException ignored){}});
            ScreenMouseEvents.allowMouseClick(screen).register((s,event)->{try{return !click(s,event.x(),event.y(),event.button());}catch(RuntimeException e){return true;}});
        });
    }

    private static boolean interactive(){var mc=Minecraft.getInstance();return mc.player!=null&&mc.level!=null;}

    private static void draw(Screen screen,GuiGraphicsExtractor g,int mx,int my){
        if(!interactive()||!(screen instanceof AbstractContainerScreen<?>)||!(screen instanceof ContainerScreenAccessor a))return;
        var font=Minecraft.getInstance().font;int w=g.guiWidth(),h=g.guiHeight();
        var st=EconomyTools.settings();
        if(st.flipsHud&&CraftFlips.bazaarMenu(SkyText.clean(screen.getTitle().getString())))
            CraftFlips.drawPanel(g,font,a.dm$leftPos(),a.dm$leftPos()+a.dm$imageWidth(),a.dm$topPos(),w,h,mx,my);
        else CraftFlips.hidePanel();
        if(EconomyTools.sideValuePanelVisible())panel(g,font,a,w,h,List.of());
    }
    private static boolean click(Screen screen,double mx,double my,int button){
        return interactive()&&button==0&&screen instanceof AbstractContainerScreen<?> && CraftFlips.click(mx,my);
    }

    // ---- item value side panel ----
    static final int BG=0xF0100010,BORDER=0x80505AFF;
    static final List<String[]> SAMPLE=List.of(
        new String[]{"§6Heroic Hyperion §d✪✪✪✪✪",""},new String[]{"§b◆ DM value","§6840M"},new String[]{"§7 npc sell","§f100k"},new String[]{"",""},
        new String[]{"§e§lValue breakdown",""},new String[]{"§7 base item","§6512M"},new String[]{"§7 recombobulator","§610.2M"},
        new String[]{"§7 enchantments","§675.1M"},new String[]{"§8   Sharpness VII","§851.6M"},new String[]{"§7 master stars (5)","§6212M"},
        new String[]{"§8 ─────────────",""},new String[]{"§f = total","§6840M"},new String[]{"",""},
        new String[]{"§e§lCraft-up cost",""},new String[]{"§7 Necron's Blade (Unrefined)","§6500M"},new String[]{"§7 L.A.S.R.'s Eye §8×8","§613.7M"},
        new String[]{"§8 ─────────────",""},new String[]{"§7 materials","§e514M"},new String[]{"§7 + upgrades","§e328M"},new String[]{"§f = craft total","§e842M §8(§7±0%§8)"});
    static List<String[]> panelRows(net.minecraft.world.item.ItemStack stack){
        var lines=ItemValueTooltip.lines(stack);
        if(lines==null||lines.length<3||lines[2].isEmpty())return null;
        var rows=new ArrayList<String[]>();
        String name=stack.getHoverName().getString();
        rows.add(new String[]{name.isEmpty()?"":"§f"+name,""});
        for(var c:lines[2]){String t=c.getString();int tab=t.indexOf('\t');rows.add(tab<0?new String[]{t,""}:new String[]{t.substring(0,tab),t.substring(tab+1)});}
        return rows;
    }
    /** Unscaled {width, height} of a panel. */
    static int[] size(Font font,List<String[]> rows){
        int left=0,right=0;
        for(var r:rows){left=Math.max(left,font.width(r[0])+(r[1].isEmpty()?0:12));right=Math.max(right,font.width(r[1]));}
        return new int[]{left+right+8,rows.size()*10+6};
    }
    static void drawPanel(GuiGraphicsExtractor g,Font font,List<String[]> rows,int x,int y,float scale){
        int[] s=size(font,rows);int pw=s[0],ph=s[1];
        var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(scale,scale);
        g.fill(0,0,pw,ph,BG);
        g.fill(0,0,pw,1,BORDER);g.fill(0,ph-1,pw,ph,BORDER);g.fill(0,0,1,ph,BORDER);g.fill(pw-1,0,pw,ph,BORDER);
        for(int i=0;i<rows.size();i++){
            var r=rows.get(i);int ry=4+i*10;
            g.text(font,r[0],4,ry,0xFFFFFFFF);
            if(!r[1].isEmpty())g.text(font,r[1],pw-4-font.width(r[1]),ry,0xFFFFFFFF);
        }
        pose.popMatrix();
    }
    /** Moved position: {x, y, scale×1000} clamped to the screen. */
    static int[] placed(int[] size,int w,int h){
        var st=EconomyTools.settings();float scale=(float)st.panelScale;
        float fit=Math.min(1f,Math.min((float)(w-4)/size[0],(float)(h-8)/size[1]));
        scale=Math.max(0.3f,Math.min(scale,Math.max(fit,0.3f)*Math.max(1f,scale)));
        int sw=Math.round(size[0]*scale),sh=Math.round(size[1]*scale);
        int x=(int)Math.max(2,Math.min(st.panelX*w,w-sw-2)),y=(int)Math.max(2,Math.min(st.panelY*h,h-sh-2));
        return new int[]{x,y,Math.round(scale*1000),sw,sh};
    }
    private static void panel(GuiGraphicsExtractor g,Font font,ContainerScreenAccessor a,int w,int h,List<int[]> avoid){
        var slot=a.dm$hoveredSlot();if(slot==null||!slot.hasItem())return;
        var rows=panelRows(slot.getItem());if(rows==null)return;
        int[] s=size(font,rows);int pw=s[0],ph=s[1];
        if(!EconomyTools.settings().panelAuto){var p=placed(s,w,h);drawPanel(g,font,rows,p[0],p[1],p[2]/1000f);return;}
        int containerLeft=a.dm$leftPos(),containerRight=a.dm$leftPos()+a.dm$imageWidth();
        int spaceLeft=containerLeft-8,spaceRight=w-containerRight-8;
        boolean useLeft=spaceLeft>=spaceRight;
        // Keep clear of a tracker drawn on the preferred side.
        for(var b:avoid){boolean onLeft=b[0]+b[2]<=containerLeft;if(onLeft==useLeft&&(useLeft?spaceRight:spaceLeft)>=Math.min(pw,120)){useLeft=!useLeft;break;}}
        int space=Math.max(60,useLeft?spaceLeft:spaceRight);
        float scale=Math.max(0.5f,Math.min(1f,Math.min((float)space/pw,(float)(h-8)/ph)))*(float)EconomyTools.settings().panelScale;
        int sw=Math.round(pw*scale),sh=Math.round(ph*scale);
        int x=useLeft?Math.max(2,containerLeft-6-sw):Math.min(w-sw-2,containerRight+6);
        int y=Math.max(4,Math.min(h-sh-4,a.dm$topPos()));
        drawPanel(g,font,rows,x,y,scale);
    }
    /** Editor model for the panel: moving it switches from "beside the inventory" to a fixed spot. */
    static HudStudio.Model panelModel(){
        return new HudStudio.Model(){
            Font font(){return Minecraft.getInstance().font;}
            public String title(){return "Item value panel";}
            public String subtitle(){return EconomyTools.settings().panelAuto?"Beside the inventory · drag to pin it in place":"Pinned · Reset puts it back beside the inventory";}
            public int[] bounds(int w,int h){var p=placed(size(font(),SAMPLE),w,h);return new int[]{p[0],p[1],p[3],p[4]};}
            public void moveTo(double l,double t,int w,int h){var st=EconomyTools.settings();var b=bounds(w,h);st.panelAuto=false;st.panelX=Math.max(0,Math.min(l,w-b[2]))/Math.max(1,w);st.panelY=Math.max(0,Math.min(t,h-b[3]))/Math.max(1,h);}
            public double scale(){return EconomyTools.settings().panelScale;}
            public void scale(double v){EconomyTools.settings().panelScale=Math.max(0.5,Math.min(2,v));}
            public double maxScale(){return 2;}
            public boolean canCenterX(){return false;}
            public boolean centerX(){return false;}
            public void centerX(boolean on,int w,int h){}
            public void reset(){var st=EconomyTools.settings();st.panelAuto=true;st.panelX=0.02;st.panelY=0.12;st.panelScale=1;}
            public void draw(GuiGraphicsExtractor g){if(!EconomyTools.sideValuePanelVisible())return;var p=placed(size(font(),SAMPLE),g.guiWidth(),g.guiHeight());drawPanel(g,font(),SAMPLE,p[0],p[1],p[2]/1000f);}
            public void save(){EconomyTools.save();}
            public java.util.function.BooleanSupplier enabled(){return EconomyTools::itemValueEnabled;}
            public Runnable toggle(){return EconomyTools::toggleItemValue;}
            public String note(){return "The module switch controls tooltip prices and the side panel together. Display options control each separately. Drag the panel to pin it; Reset restores automatic placement.";}
            public void controls(DmStudio.Form f,HudStudio page){
                var s=EconomyTools.settings();
                f.header("Display");
                f.toggle("Show side breakdown panel","The price breakdown beside inventories, including this editor preview.",()->s.valuePanel,()->{s.valuePanel=!s.valuePanel;EconomyTools.save();});
                f.toggle("Show tooltip estimates","Prices and the Shift breakdown in item lore.",()->s.valueTooltip,()->{s.valueTooltip=!s.valueTooltip;EconomyTools.save();});
                f.header("Placement");
                f.toggle("Beside the inventory","Follows the inventory. Off keeps the panel at its saved position.",()->s.panelAuto,()->{s.panelAuto=!s.panelAuto;EconomyTools.save();});
                f.header("Tooltip");
                f.choice("Value prices",List.of(SkyData.Source.values()),()->s.valueSource,v->{s.valueSource=v;EconomyTools.save();},v->v==SkyData.Source.INSTANT_BUY?"Bazaar instant buy":"Bazaar instant sell");
                f.slider("Enchantments listed",0,20,1,()->s.enchantCap,v->{s.enchantCap=(int)Math.round(v);EconomyTools.save();},v->String.valueOf(Math.round(v)));
                f.slider("Star materials listed",0,10,1,()->s.starCap,v->{s.starCap=(int)Math.round(v);EconomyTools.save();},v->String.valueOf(Math.round(v)));
            }
        };
    }
}
