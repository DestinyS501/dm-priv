package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.util.function.Consumer;

/**
 * A miniature of the whole game screen inside the studio workspace: DM's own grassy-mountain
 * backdrop (a static 320×180 texture), vanilla hotbar, hearts, food, XP bar and crosshair at
 * their real GUI sizes, and any HUD drawn by its own renderer at its saved place. Everything is
 * drawn in full-screen GUI coordinates through one pose scale, so the preview matches the game.
 */
final class DmStage {
    static final Identifier SCENERY=Identifier.fromNamespaceAndPath("spotify_dm","textures/gui/scenery.png");
    private static final Identifier HOTBAR=Identifier.withDefaultNamespace("hud/hotbar"),HEART=Identifier.withDefaultNamespace("hud/heart/full"),
        FOOD=Identifier.withDefaultNamespace("hud/food_full"),XP=Identifier.withDefaultNamespace("hud/experience_bar_background"),CROSSHAIR=Identifier.withDefaultNamespace("hud/crosshair");
    int x,y,w,h;float k=1;int screenW,screenH;

    /** Fits a screenW×screenH view into the area, centred, keeping the game's aspect ratio. */
    void layout(int areaX,int areaY,int areaW,int areaH,int screenW,int screenH){
        this.screenW=Math.max(1,screenW);this.screenH=Math.max(1,screenH);
        areaW=Math.max(1,areaW);areaH=Math.max(1,areaH);
        k=Math.min(areaW/(float)this.screenW,areaH/(float)this.screenH);
        w=Math.max(1,Math.round(this.screenW*k));h=Math.max(1,Math.round(this.screenH*k));
        x=areaX+(areaW-w)/2;y=areaY+(areaH-h)/2;
    }
    boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    double vx(double mx){return (mx-x)/k;}
    double vy(double my){return (my-y)/k;}

    /** Backdrop and vanilla HUD furniture, clipped to [clipX, clipX+clipW). */
    void backdrop(GuiGraphicsExtractor g,int clipX,int clipW){
        g.enableScissor(clipX,y,clipX+clipW,y+h);
        // Cover-fit the 16:9 scenery to the stage.
        float tex=320f/180f,stage=w/(float)h;int sw,sh;
        if(stage>tex){sw=w;sh=Math.round(w/tex);}else{sh=h;sw=Math.round(h*tex);}
        g.blit(RenderPipelines.GUI_TEXTURED,SCENERY,x+(w-sw)/2,y+(h-sh)/2,0,0,sw,sh,320,180,320,180);
        var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(k,k);
        int hx=screenW/2-91,hy=screenH-22;
        g.blitSprite(RenderPipelines.GUI_TEXTURED,HOTBAR,hx,hy,182,22);
        g.blitSprite(RenderPipelines.GUI_TEXTURED,XP,hx,hy-7,182,5);
        for(int i=0;i<10;i++){g.blitSprite(RenderPipelines.GUI_TEXTURED,HEART,hx+i*8,hy-17,9,9);g.blitSprite(RenderPipelines.GUI_TEXTURED,FOOD,hx+182-9-i*8,hy-17,9,9);}
        g.blitSprite(RenderPipelines.GUI_TEXTURED,CROSSHAIR,screenW/2-7,screenH/2-7,15,15);
        pose.popMatrix();
        g.disableScissor();
    }
    /** Draws HUD content in full-screen coordinates, clipped to part of the stage. */
    void hud(GuiGraphicsExtractor g,int clipX,int clipW,Consumer<GuiGraphicsExtractor> draw){
        g.enableScissor(clipX,y,clipX+clipW,y+h);
        var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(k,k);
        try{draw.accept(g);}catch(RuntimeException ignored){}
        pose.popMatrix();g.disableScissor();
    }
    void full(GuiGraphicsExtractor g,Consumer<GuiGraphicsExtractor> draw){backdrop(g,x,w);if(draw!=null)hud(g,x,w,draw);frame(g);}
    void frame(GuiGraphicsExtractor g){DmUi.roundOutline(g,x-1,y-1,w+2,h+2,DmUi.LINE);}
    /** Outline around a full-screen rectangle (selection, guides). */
    void box(GuiGraphicsExtractor g,int[] r,int color){
        int ax=x+Math.round(r[0]*k),ay=y+Math.round(r[1]*k),bx=x+Math.round((r[0]+r[2])*k),by=y+Math.round((r[1]+r[3])*k);
        g.fill(ax-2,ay-2,bx+2,ay-1,color);g.fill(ax-2,by+1,bx+2,by+2,color);g.fill(ax-2,ay-1,ax-1,by+1,color);g.fill(bx+1,ay-1,bx+2,by+1,color);
    }
    /** Placement-only reference grid, with a bounded number of simple fills. */
    void grid(GuiGraphicsExtractor g){
        int step=Math.max(24,Math.max(w,h)/20);
        for(int xx=x+step;xx<x+w;xx+=step)g.fill(xx,y,xx+1,y+h,0x24FFFFFF);
        for(int yy=y+step;yy<y+h;yy+=step)g.fill(x,yy,x+w,yy+1,0x24FFFFFF);
        guideX(g,0x556CE1D0);guideY(g,0x556CE1D0);
    }
    void guideX(GuiGraphicsExtractor g,int color){int cx=x+w/2;g.fill(cx,y,cx+1,y+h,color);}
    void guideY(GuiGraphicsExtractor g,int color){int cy=y+h/2;g.fill(x,cy,x+w,cy+1,color);}
    static void tag(GuiGraphicsExtractor g,String text,int x,int y){
        int w=DmUi.font().width(text)+8;DmUi.round(g,x,y,w,12,0xCC111217);DmUi.text(g,text,x+4,y+2,DmUi.TEXT);
    }
}
