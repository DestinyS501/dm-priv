package dev.dm.spotify;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * /dm gui: every DM HUD on one screen. Drag any of them to move it, scroll over one to resize it,
 * R resets the one under the mouse, X/Y centre it. Each HUD's own model does the clamping and saving.
 */
final class HudEditor extends Screen {
    private final List<HudStudio.Model> models=new ArrayList<>();
    private HudStudio.Model dragging;
    private double grabX,grabY;

    private HudEditor(){super(Component.literal("DM HUDs"));}
    static void open(){var mc=Minecraft.getInstance();mc.schedule(()->mc.gui.setScreen(new HudEditor()));}

    static List<HudStudio.Model> models(){
        var out=new ArrayList<HudStudio.Model>();
        List<Supplier<HudStudio.Model>> all=new ArrayList<>(List.of(
            SpotifyStudio::live,SlayerHud::model,SlayerVisuals::hudModel,SlayerSpawnTitle::model,RagnarokHud::model,
            KatanaAbility::model,VoidgloomLaserTimer::model,InventoryHud::model,TrevorTitle::model,FireVeil::model,
            WispLantern::model,LoadoutTitle::model,ProfitScreens::panelModel));
        for(var t:ProfitTrackers.ALL)all.add(()->t.model(DmHome.Category.ECONOMY));
        for(var s:all){try{var m=s.get();if(m!=null)out.add(m);}catch(RuntimeException ignored){}}
        return out;
    }
    @Override protected void init(){if(models.isEmpty())models.addAll(models());}

    private static boolean on(HudStudio.Model m){var e=m.enabled();return e==null||e.getAsBoolean();}
    private static boolean inside(int[] b,double x,double y){return x>=b[0]-2&&x<=b[0]+b[2]+2&&y>=b[1]-2&&y<=b[1]+b[3]+2;}
    /** The smallest HUD under the mouse, so a small one on top of a big one can still be picked. */
    private HudStudio.Model at(double x,double y){
        HudStudio.Model best=null;long area=Long.MAX_VALUE;
        for(var m:models){try{var b=m.bounds(width,height);long a=(long)b[2]*b[3];if(inside(b,x,y)&&a<area){best=m;area=a;}}catch(RuntimeException ignored){}}
        return best;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0x66000000);
        g.fill(width/2,0,width/2+1,height,0x229C87DD);g.fill(0,height/2,width,height/2+1,0x229C87DD);
        var hover=dragging!=null?dragging:at(mx,my);
        for(var m:models){
            try{
                m.draw(g);
                var b=m.bounds(width,height);boolean active=m==hover;
                int color=active?DmUi.PINK:on(m)?0x999C87DD:0x66FF5555;
                g.fill(b[0]-1,b[1]-1,b[0]+b[2]+1,b[1],color);g.fill(b[0]-1,b[1]+b[3],b[0]+b[2]+1,b[1]+b[3]+1,color);
                g.fill(b[0]-1,b[1],b[0],b[1]+b[3],color);g.fill(b[0]+b[2],b[1],b[0]+b[2]+1,b[1]+b[3],color);
                String label=m.title()+(on(m)?"":" (off)")+(active?" · "+m.scaleText():"");
                int lw=DmUi.font().width(label)+6,ly=b[1]>=12?b[1]-11:b[1]+b[3]+2;
                if(active||!on(m)){g.fill(b[0],ly,b[0]+lw,ly+10,0xCC111217);DmUi.text(g,label,b[0]+3,ly+1,active?DmUi.TEXT:DmUi.MUTED);}
            }catch(RuntimeException ignored){}
        }
        String hint="Drag to move · scroll to resize · R reset · X / Y centre · Esc done";
        int w=DmUi.font().width(hint)+12,hy=height-18;
        DmUi.round(g,(width-w)/2,hy,w,13,0xCC111217);DmUi.centered(g,hint,width/2,hy+3,DmUi.TEXT);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT)return false;
        var m=at(e.x(),e.y());if(m==null)return false;
        var b=m.bounds(width,height);dragging=m;grabX=e.x()-b[0];grabY=e.y()-b[1];return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(dragging==null)return false;
        HudPlacement.drag(dragging,e.x()-grabX,e.y()-grabY,width,height);return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(dragging==null)return false;
        dragging.save();dragging=null;return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        var m=at(x,y);if(m==null||vertical==0)return false;
        double step=Math.max(m.scaleStep(),0.05);
        m.scale(Math.max(m.minScale(),Math.min(m.maxScale(),m.scale()+Math.signum(vertical)*step)));
        m.save();return true;
    }
    @Override public boolean keyPressed(KeyEvent e){
        var mc=Minecraft.getInstance();
        double mx=mc.mouseHandler.xpos()*width/mc.getWindow().getScreenWidth(),my=mc.mouseHandler.ypos()*height/mc.getWindow().getScreenHeight();
        var m=at(mx,my);
        if(m!=null){
            if(e.key()==InputConstants.KEY_R){m.reset();m.save();return true;}
            if(e.key()==InputConstants.KEY_X){HudPlacement.snapX(m,width,height);m.save();return true;}
            if(e.key()==InputConstants.KEY_Y){HudPlacement.snapY(m,width,height);m.save();return true;}
        }
        return super.keyPressed(e);
    }
    @Override public void onClose(){for(var m:models){try{m.save();}catch(RuntimeException ignored){}}Minecraft.getInstance().gui.setScreen(null);}
    @Override public boolean isPauseScreen(){return false;}
}
