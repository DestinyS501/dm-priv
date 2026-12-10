package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * The shared HUD editor: the real HUD drawn on the preview stage, dragged and scrolled there,
 * with position, size and the HUD's own appearance controls docked on the right. "Full size"
 * hides the panels and edits at 1:1 over the whole screen, exactly like the original editors.
 * Each HUD supplies a {@link Model} built from its own existing bounds, clamping and save code.
 */
class HudStudio extends DmStudio {
    /** One HUD's editing surface. All coordinates are full-screen GUI coordinates. */
    interface Model {
        String title();
        default String subtitle(){return "Drag on the preview · scroll to resize";}
        /** {x, y, width, height} of the HUD for a screen of this size. */
        int[] bounds(int screenW,int screenH);
        /** Place the HUD's top-left corner, applying its own clamping. */
        void moveTo(double left,double top,int screenW,int screenH);
        double scale();
        void scale(double value);
        default double minScale(){return 0.5;}
        default double maxScale(){return 3;}
        default double scaleStep(){return 0.01;}
        default String scaleText(){return String.format(Locale.ROOT,"%.0f%%",scale()*100);}
        default boolean canCenterX(){return true;}
        boolean centerX();
        void centerX(boolean on,int screenW,int screenH);
        default boolean canCenterY(){return false;}
        default boolean centerY(){return false;}
        default void centerY(boolean on,int screenW,int screenH){}
        void reset();
        /** Draw the HUD (or a representative sample) at full-screen coordinates. */
        void draw(GuiGraphicsExtractor g);
        void save();
        default BooleanSupplier enabled(){return null;}
        default Runnable toggle(){return null;}
        /** HUD-specific inspector rows (appearance, replay, colours, sub-pages). */
        default void controls(DmStudio.Form form,HudStudio page){}
        default String note(){return "";}
    }

    private final Model model;
    protected final DmStage stage=new DmStage();
    protected boolean dragging,fullSize;
    private double grabX,grabY;
    private int drags;

    HudStudio(Model model,DmHome.Category section){super(model.title(),section);this.model=model;}
    static void open(Model model,DmHome.Category section){show(()->new HudStudio(model,section));}
    Model model(){return model;}
    boolean fullSize(){return fullSize;}

    @Override String subtitle(){return model.subtitle();}
    @Override BooleanSupplier enabledState(){return model.enabled();}
    @Override Runnable enabledToggle(){return model.toggle();}
    @Override String inspectorTitle(){return "Editor";}
    @Override boolean chromeless(){return fullSize;}
    @Override boolean compactDrawerDefaultOpen(){return width>=420;}

    @Override void build(){
        if(fullSize){
            widget(new DmUi.Button(width/2-92,6,90,18,"Exit full size","‹",DmUi.Kind.PRIMARY,()->{fullSize=false;refresh();}));
            widget(new DmUi.Button(width/2+2,6,90,18,"Reset",DmUi.Kind.SECONDARY,()->{model.reset();model.save();}));
            return;
        }
        positionControls(inspector);
        model.controls(inspector,this);
        String note=model.note();if(!note.isEmpty()){inspector.gap(4);inspector.note(note);}
    }
    /** Position, alignment and size rows shared by every HUD editor. */
    void positionControls(Form f){
        f.header("Position");
        if(model.canCenterX())f.toggle("Centre horizontally","Stays centred as text changes.",model::centerX,()->{model.centerX(!model.centerX(),width,height);model.save();});
        if(model.canCenterY())f.toggle("Centre vertically",null,model::centerY,()->{model.centerY(!model.centerY(),width,height);model.save();});
        f.slider("Size",model.minScale(),model.maxScale(),model.scaleStep(),model::scale,v->{model.scale(v);},v->String.format(Locale.ROOT,"%.0f%%",v*100));
        f.field("Exact size (%)",()->String.format(Locale.ROOT,"%.1f",model.scale()*100).replaceAll("\\.0$",""),7,
            s->{try{double v=Double.parseDouble(s.trim().replace("%",""))/100;return Double.isFinite(v)&&v>=model.minScale()-1e-9&&v<=model.maxScale()+1e-9;}catch(NumberFormatException e){return false;}},
            s->{model.scale(Double.parseDouble(s.trim().replace("%",""))/100);});
        f.buttons("Reset",DmUi.Kind.SECONDARY,()->{model.reset();model.save();refresh();},"Full size",DmUi.Kind.SECONDARY,()->{fullSize=true;refresh();});
    }
    /** Workspace rectangle given to the preview stage. */
    int[] stageArea(){return new int[]{workX,workY+2,workW,workH-2};}
    /** Whether a press at this x may start dragging (compare mode limits it to the edit side). */
    boolean grabAllowed(double mx){return true;}
    @Override void afterBuild(){
        if(fullSize)stage.layout(0,0,width,height,width,height);
        else{int[] a=stageArea();stage.layout(a[0],a[1],a[2],a[3],width,height);}
    }

    @Override void drawChromeless(GuiGraphicsExtractor g,int mx,int my,float delta){
        stage.full(g,model::draw);
        if(model.centerX())stage.guideX(g,0x66FF2EB2);if(model.centerY())stage.guideY(g,0x66FF2EB2);
        stage.box(g,model.bounds(width,height),DmUi.PINK);
        String hint="Full size · drag to move · scroll to resize · "+model.scaleText();
        int w=DmUi.font().width(hint)+12;DmUi.round(g,(width-w)/2,28,w,13,0xCC111217);DmUi.centered(g,hint,width/2,31,DmUi.TEXT);
    }
    @Override void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){
        stage.full(g,model::draw);
        if(model.centerX())stage.guideX(g,0x55FF2EB2);if(model.centerY())stage.guideY(g,0x55FF2EB2);
        var b=model.bounds(width,height);
        boolean hover=stage.contains(mx,my)&&inside(b,stage.vx(mx),stage.vy(my));
        stage.box(g,b,dragging||hover?DmUi.PINK:0x99FF2EB2);
        String size=model.scaleText();int w=DmUi.font().width(size)+8;
        DmUi.round(g,stage.x+stage.w-w-4,stage.y+4,w,12,0xCC111217);DmUi.text(g,size,stage.x+stage.w-w,stage.y+6,DmUi.TEXT);
    }
    private static boolean inside(int[] b,double x,double y){return x>=b[0]-3&&x<=b[0]+b[2]+3&&y>=b[1]-3&&y<=b[1]+b[3]+3;}

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(super.mouseClicked(e,twice))return true;
        if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||!stage.contains(e.x(),e.y())||overInspector(e.x())||!grabAllowed(e.x()))return false;
        var b=model.bounds(width,height);double vx=stage.vx(e.x()),vy=stage.vy(e.y());
        if(!inside(b,vx,vy))return false;
        dragging=true;grabX=vx-b[0];grabY=vy-b[1];drags=0;return true;
    }
    private boolean overInspector(double mx){return !fullSize&&inspectorOpen&&mx>=inspX;}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(dragging&&e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){
            double left=stage.vx(e.x())-grabX,top=stage.vy(e.y())-grabY;
            var b=model.bounds(width,height);
            // Like the original editors: a centred HUD stays centred while dragged within 3 px of it.
            if(model.canCenterX()&&model.centerX()&&Math.abs(left-b[0])<3){model.moveTo(b[0],top,width,height);model.centerX(true,width,height);}
            else{if(model.canCenterX()&&model.centerX())model.centerX(false,width,height);model.moveTo(left,top,width,height);}
            drags++;return true;
        }
        return super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(dragging&&e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){dragging=false;model.save();if(!fullSize)layoutForms();return true;}
        return super.mouseReleased(e);
    }
    @Override public boolean mouseScrolled(double mx,double my,double h,double v){
        if(v!=0&&stage.contains(mx,my)&&!overInspector(mx)){model.scale(Math.max(model.minScale(),Math.min(model.maxScale(),model.scale()+v*model.scaleStep())));if(!fullSize)layoutForms();return true;}
        return super.mouseScrolled(mx,my,h,v);
    }
    @Override public boolean keyPressed(KeyEvent e){
        if(fullSize&&e.key()==InputConstants.KEY_ESCAPE){fullSize=false;refresh();return true;}
        return super.keyPressed(e);
    }
    @Override public void removed(){model.save();super.removed();}
}
