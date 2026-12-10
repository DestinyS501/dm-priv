package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import java.util.function.*;

/**
 * "Docked studio" page used by every screen below /dm: persistent category navigation on the
 * left, Back + breadcrumb, a workspace in the middle and contextual controls on the right.
 * Back (button or Escape) returns to the exact screen instance that opened the page, so its
 * category, scroll position and selection are preserved. Narrow windows collapse the navigation
 * into a menu and turn the inspector into a drawer. Flat fills only; widgets are rebuilt only on
 * layout or scroll changes, never per frame.
 */
abstract class DmStudio extends Screen {
    static final int NAV_W=104,HEADER_H=26,GAP=6;
    protected final Screen parent;
    protected final DmHome.Category section;
    private boolean navOpen;
    protected boolean inspectorOpen=true;
    private boolean inspectorTouched;
    protected int navX,navW,workX,workY,workW,workH,inspX,inspY,inspW,inspH;
    protected final Form work=new Form(),inspector=new Form();
    private final List<AbstractWidget> chrome=new ArrayList<>();

    DmStudio(String title,DmHome.Category section){
        super(Component.literal(title));
        var current=Minecraft.getInstance().gui.screen();
        this.parent=current instanceof DmHome||current instanceof DmStudio?current:null;
        // Highlight where the user came from (e.g. HUDs), falling back to the feature's own section.
        this.section=current instanceof DmHome h&&h.category()!=null?h.category():current instanceof DmStudio s?s.section:section;
    }
    /** Opens a DM page on the next tick, after any chat screen closes; its parent is the current DM screen. */
    static void show(Supplier<? extends Screen> page){var mc=Minecraft.getInstance();mc.schedule(()->mc.gui.setScreen(page.get()));}

    // ---- page contract -------------------------------------------------------------------------
    String subtitle(){return "";}
    /** Optional feature switch shown beside the page title. */
    BooleanSupplier enabledState(){return null;}
    Runnable enabledToggle(){return null;}
    /** Fill the workspace and/or inspector forms. Called on every (re)layout. */
    abstract void build();
    /** Custom workspace drawing below the title (stage, records, previews). */
    void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){}
    /** Pages that need the whole workspace (HUD stage) return true; forms scroll inside it. */
    boolean compactDrawerDefaultOpen(){return true;}
    /** Called before leaving through Back/Escape/navigation; return false to stay. */
    boolean beforeLeave(Runnable leave){return true;}

    // ---- layout ---------------------------------------------------------------------------------
    boolean compact(){return width<560||height<250;}
    boolean narrowInspector(){return width<460;}
    int inspectorWidth(){return compact()?Math.min(165,Math.max(130,width*2/5)):Math.max(150,Math.min(190,width/4));}
    int titleHeight(){return 30;}

    @Override protected final void init(){
        chrome.clear();
        boolean compact=compact();
        if(compact&&!inspectorTouched)inspectorOpen=compactDrawerDefaultOpen();
        navW=compact?0:NAV_W;navX=0;
        int top=HEADER_H;
        int iw=inspectorWidth();
        // The inspector always docks (never overlaps the workspace); Hide gives the workspace its width.
        boolean roomy=!compact;
        workX=navW+GAP;workY=top+titleHeight();
        workW=width-workX-GAP-(inspectorOpen?iw+GAP:0);workH=height-workY-GAP;
        inspW=iw;inspX=width-iw-(roomy?GAP:0);inspY=roomy?top+4:top;inspH=height-inspY-(roomy?GAP:0);
        work.clear();inspector.clear();work.width=workW;inspector.width=inspW-16;
        if(chromeless()){build();afterBuild();return;}
        // Header: Back, breadcrumb (drawn), menu/inspector toggles and close.
        int x=navW+GAP;
        if(compact)widget(DmUi.Button.icon(4,4,18,18,"≡","Menu",DmUi.Kind.GHOST,()->{navOpen=!navOpen;rebuildWidgets();}));
        widget(new DmUi.Button(compact?26:x,4,44,18,"Back","‹",DmUi.Kind.SECONDARY,this::back));
        widget(DmUi.Button.icon(width-22,4,18,18,"✕","Close",DmUi.Kind.GHOST,this::closeAll));
        widget(new DmUi.Button(width-26-62,4,60,18,inspectorOpen?"Hide":"Controls",inspectorOpen?"»":"«",DmUi.Kind.GHOST,()->{inspectorOpen=!inspectorOpen;inspectorTouched=true;rebuildWidgets();}));
        var state=enabledState();var toggle=enabledToggle();
        if(state!=null&&toggle!=null){
            int tx=workX+workW-30;
            chrome.add(addRenderableWidget(new DmUi.Toggle(tx,top+9,state,()->{toggle.run();rebuildWidgets();},getTitle().getString()+" enabled")));
        }
        build();
        work.place(this,workX,workY+workTop(),workW,workH-workTop());
        if(inspectorOpen)inspector.place(this,inspX+8,inspY+24,inspW-16,inspH-30-inspectorFooter());
        if(compact&&navOpen){
            int y=HEADER_H+4;
            for(var c:DmHome.Category.values()){
                var cat=c;chrome.add(addRenderableWidget(new DmUi.Button(4,y,NAV_W-8,16,c.title,DmUi.Kind.GHOST,()->navigate(cat))));y+=17;
            }
        }else if(!compact){
            int y=HEADER_H+22;
            for(var c:DmHome.Category.values()){var cat=c;chrome.add(addRenderableWidget(new NavItem(4,y,NAV_W-8,c,()->navigate(cat))));y+=18;}
        }
        afterBuild();
    }
    /** Height reserved for always-visible buttons at the bottom of the inspector (Apply/Revert). */
    int inspectorFooter(){return 0;}
    /** True while a page takes over the whole screen (full-size HUD editing). */
    boolean chromeless(){return false;}
    /** Extra vertical space reserved at the top of the workspace (presets, tabs). */
    int workTop(){return 0;}
    void afterBuild(){}
    protected <T extends AbstractWidget> T widget(T w){chrome.add(addRenderableWidget(w));return w;}

    private final class NavItem extends DmUi.Control {
        private final DmHome.Category category;private final Runnable action;
        NavItem(int x,int y,int w,DmHome.Category category,Runnable action){super(x,y,w,16,Component.literal(category.title));this.category=category;this.action=action;}
        @Override void press(){action.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            boolean on=category==section;
            if(on){DmUi.round(g,getX(),getY(),getWidth(),getHeight(),DmUi.PINK_WASH);g.fill(getX(),getY()+2,getX()+2,getY()+getHeight()-2,DmUi.PINK);}
            else if(hot())DmUi.round(g,getX(),getY(),getWidth(),getHeight(),0x12FFFFFF);
            DmUi.text(g,category.title,getX()+8,getY()+4,on?DmUi.TEXT:DmUi.MUTED);
        }
    }

    // ---- navigation -----------------------------------------------------------------------------
    List<String> crumbs(){
        var list=new ArrayList<String>();
        if(parent instanceof DmStudio s)list.addAll(s.crumbs());
        else if(parent instanceof DmHome h){list.add("DM");list.add(h.categoryTitle());}
        else{list.add("DM");if(section!=null)list.add(section.title);}
        list.add(getTitle().getString());
        return list;
    }
    private DmHome root(){
        Screen s=parent;
        while(s instanceof DmStudio st)s=st.parent;
        return s instanceof DmHome h?h:null;
    }
    void back(){
        if(!beforeLeave(this::leaveBack))return;
        leaveBack();
    }
    private void leaveBack(){
        var mc=Minecraft.getInstance();
        if(parent!=null)mc.gui.setScreen(parent);else DmHome.openNow(section);
    }
    void navigate(DmHome.Category category){
        Runnable go=()->{var home=root();if(home!=null){home.show(category);Minecraft.getInstance().gui.setScreen(home);}else DmHome.openNow(category);};
        if(beforeLeave(go))go.run();
    }
    void closeAll(){Runnable go=()->Minecraft.getInstance().gui.setScreen(null);if(beforeLeave(go))go.run();}
    /** Opens a child page whose Back returns here with this page's state intact. */
    void open(Supplier<? extends Screen> page){var mc=Minecraft.getInstance();mc.gui.setScreen(page.get());}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(KeyEvent e){
        if(e.key()==InputConstants.KEY_ESCAPE){back();return true;}
        return super.keyPressed(e);
    }
    @Override public boolean isPauseScreen(){return false;}

    // ---- drawing --------------------------------------------------------------------------------
    void drawChromeless(GuiGraphicsExtractor g,int mx,int my,float delta){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(chromeless()){drawChromeless(g,mx,my,delta);super.extractRenderState(g,mx,my,delta);return;}
        g.fill(0,0,width,height,DmUi.BG);
        boolean compact=compact();
        if(!compact){
            g.fill(0,0,navW,height,DmUi.SIDE);g.fill(navW-1,0,navW,height,DmUi.LINE_SOFT);
            DmUi.bold(g,"DM",10,9,DmUi.TEXT);
        }
        // Header with breadcrumb.
        g.fill(navW,HEADER_H-1,width,HEADER_H,DmUi.LINE_SOFT);
        int bx=(compact?26:navW+GAP)+50;
        var crumbs=crumbs();var text=new StringBuilder();
        int room=width-bx-100;
        int cx=bx;
        for(int i=0;i<crumbs.size();i++){
            boolean last=i==crumbs.size()-1;String c=crumbs.get(i);
            String piece=DmUi.fit(c,Math.max(20,room/Math.max(1,crumbs.size())));
            if(i==0&&c.equals("DM")){DmUi.bold(g,"DM",cx,9,DmUi.PINK);cx+=DmUi.boldWidth("DM");}
            else if(last){DmUi.bold(g,piece,cx,9,DmUi.TEXT);cx+=DmUi.boldWidth(piece);}
            else{DmUi.text(g,piece,cx,9,DmUi.MUTED);cx+=DmUi.font().width(piece);}
            if(!last){DmUi.text(g," › ",cx,9,DmUi.FAINT);cx+=DmUi.font().width(" › ");}
        }
        // Page title row.
        int ty=HEADER_H+6;
        DmUi.bold(g,DmUi.fit(getTitle().getString(),workW-40),workX,ty,DmUi.TEXT);
        String sub=subtitle();if(!sub.isEmpty())DmUi.text(g,DmUi.fit(sub,workW-40),workX,ty+12,DmUi.FAINT);
        drawWorkspace(g,mx,my,delta);
        work.draw(g,mx,my);
        if(inspectorOpen){
            DmUi.round(g,inspX,inspY,inspW,inspH,DmUi.PANEL);
            DmUi.bold(g,inspectorTitle(),inspX+8,inspY+8,DmUi.TEXT);
            inspector.draw(g,mx,my);
            if(inspectorFooter()>0)g.fill(inspX+8,inspY+inspH-inspectorFooter()-4,inspX+inspW-8,inspY+inspH-inspectorFooter()-3,DmUi.LINE_SOFT);
        }
        if(compact&&navOpen){g.fill(0,HEADER_H,NAV_W,height,DmUi.SIDE);g.fill(NAV_W,HEADER_H,NAV_W+1,height,DmUi.LINE);}
        super.extractRenderState(g,mx,my,delta);
        drawOverlay(g,mx,my,delta);
    }
    String inspectorTitle(){return "Controls";}
    void drawOverlay(GuiGraphicsExtractor g,int mx,int my,float delta){}
    @Override public boolean mouseScrolled(double mx,double my,double h,double v){
        if(inspectorOpen&&mx>=inspX&&mx<inspX+inspW&&my>=inspY&&inspector.scroll(v)){layoutForms();return true;}
        if(mx>=workX&&mx<workX+workW&&my>=workY&&work.scroll(v)){layoutForms();return true;}
        return super.mouseScrolled(mx,my,h,v);
    }
    /** Re-place both forms (after scrolling or a value change that alters rows). */
    void layoutForms(){
        work.removeFrom(this);inspector.removeFrom(this);
        work.place(this,workX,workY+workTop(),workW,workH-workTop());
        if(inspectorOpen)inspector.place(this,inspX+8,inspY+24,inspW-16,inspH-30-inspectorFooter());
    }
    /** Full rebuild keeping scroll positions (used when a control changes the set of rows). */
    void refresh(){rebuildWidgets();}
    <T extends net.minecraft.client.gui.components.events.GuiEventListener&net.minecraft.client.gui.components.Renderable&net.minecraft.client.gui.narration.NarratableEntry> T add(T w){return addRenderableWidget(w);}
    void drop(net.minecraft.client.gui.components.events.GuiEventListener w){removeWidget(w);}

    // ---- forms ----------------------------------------------------------------------------------
    /** A vertical list of labelled controls that scrolls within its region. */
    static final class Form {
        interface Factory { AbstractWidget make(int x,int y,int w); }
        interface Painter { void paint(GuiGraphicsExtractor g,int x,int y,int w,int mx,int my); }
        record Item(int height,Painter painter,Factory factory,int controlOffset,boolean fullWidth) {}
        private final List<Item> items=new ArrayList<>();
        private final List<AbstractWidget> widgets=new ArrayList<>();
        private int x,y,w,h,scroll,total;
        private DmStudio owner;
        void clear(){items.clear();}
        boolean isEmpty(){return items.isEmpty();}
        Form add(int height,Painter painter,Factory factory,int controlOffset,boolean fullWidth){items.add(new Item(height,painter,factory,controlOffset,fullWidth));return this;}
        Form header(String text){
            return add(items.isEmpty()?16:20,(g,x,y,w,mx,my)->DmUi.text(g,text.toUpperCase(Locale.ROOT),x,y+(items.isEmpty()?2:8),DmUi.PINK),null,0,true);
        }
        /** Region width known at build time, so wrapped notes reserve the right height. */
        int width=180;
        Form note(String text){return wrapped(text,width,DmUi.FAINT);}
        /** Wrapped note whose height follows the actual region width (call after place sizes are known). */
        Form wrapped(String text,int width,int color){
            int count=Math.max(1,DmUi.font().split(Component.literal(text),Math.max(40,width)).size());
            return add(count*10+4,(g,x,y,w,mx,my)->g.textWithWordWrap(DmUi.font(),Component.literal(text),x,y+1,w,color,false),null,0,true);
        }
        Form toggle(String label,String help,BooleanSupplier state,Runnable flip){
            boolean two=help!=null&&!help.isEmpty();
            return add(two?28:20,(g,x,y,w,mx,my)->{DmUi.text(g,DmUi.fit(label,w-36),x,y+4,DmUi.TEXT);if(two)DmUi.text(g,DmUi.fit(help,w-36),x,y+15,DmUi.FAINT);},
                (x,y,w)->new DmUi.Toggle(x+w-28,y+(two?7:3),state,flip,label),0,false);
        }
        Form slider(String label,double min,double max,double step,DoubleSupplier get,DoubleConsumer set,DoubleFunction<String> format){
            DmUi.Slider[] ref=new DmUi.Slider[1];
            return add(30,(g,x,y,w,mx,my)->{DmUi.text(g,DmUi.fit(label,w-50),x,y+2,DmUi.TEXT);String v=ref[0]==null?format.apply(get.getAsDouble()):ref[0].valueText();DmUi.text(g,v,x+w-DmUi.font().width(v),y+2,DmUi.MUTED);},
                (x,y,w)->ref[0]=new DmUi.Slider(x,y+13,w,min,max,step,get,set,format,label),0,true);
        }
        <T> Form choice(String label,List<T> options,Supplier<T> get,Consumer<T> set,Function<T,String> name){
            return add(30,(g,x,y,w,mx,my)->DmUi.text(g,DmUi.fit(label,w),x,y+2,DmUi.TEXT),(x,y,w)->new DmUi.Choice<>(x,y+12,w,options,get,set,name,label),0,true);
        }
        Form button(String label,DmUi.Kind kind,Runnable action){return add(24,null,(x,y,w)->new DmUi.Button(x,y+2,w,18,label,kind,action),0,true);}
        Form buttons(String a,DmUi.Kind ka,Runnable ra,String b,DmUi.Kind kb,Runnable rb){
            add(24,null,(x,y,w)->new DmUi.Button(x,y+2,(w-4)/2,18,a,ka,ra),0,true);
            Item first=items.removeLast();
            return add(24,null,(x,y,w)->new Group(first.factory().make(x,y,w),new DmUi.Button(x+(w-4)/2+4,y+2,w-(w-4)/2-4,18,b,kb,rb)),0,true);
        }
        Form link(String label,String detail,Supplier<String> value,Runnable action){
            boolean two=detail!=null&&!detail.isEmpty();
            return add(two?30:24,null,(x,y,w)->new DmUi.Link(x,y+2,w,two?26:20,label,detail,value,action),0,true);
        }
        Form field(String label,Supplier<String> value,int max,Predicate<String> valid,Consumer<String> apply){
            EditBox[] ref=new EditBox[1];
            return add(32,(g,x,y,w,mx,my)->{DmUi.text(g,DmUi.fit(label,w),x,y+2,DmUi.TEXT);if(ref[0]!=null)DmUi.fieldBackground(g,ref[0],valid.test(ref[0].getValue()));},
                (x,y,w)->{var box=DmUi.field(x,y+12,w,label,value.get(),max,null);box.setResponder(s->{if(valid.test(s))apply.accept(s);});return ref[0]=box;},0,true);
        }
        Form custom(int height,Painter painter){return add(height,painter,null,0,true);}
        Form gap(int height){return add(height,null,null,0,true);}

        /** Several widgets placed by one factory (button pairs, swatch rows). */
        static final class Group extends AbstractWidget {
            final List<AbstractWidget> parts;
            Group(AbstractWidget... parts){super(0,0,0,0,Component.empty());this.parts=List.of(parts);}
            Group(List<? extends AbstractWidget> parts){super(0,0,0,0,Component.empty());this.parts=List.copyOf(parts);}
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){}
            @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out){}
        }
        int contentHeight(){int t=0;for(var i:items)t+=i.height+2;return t;}
        boolean scroll(double v){
            if(total<=h||v==0)return false;
            int next=Math.max(0,Math.min(total-h,scroll-(int)Math.signum(v)*20));
            if(next==scroll)return false;scroll=next;return true;
        }
        void place(DmStudio owner,int x,int y,int w,int h){
            this.owner=owner;this.x=x;this.y=y;this.w=w;this.h=h;total=contentHeight();scroll=Math.max(0,Math.min(scroll,Math.max(0,total-h)));
            int cy=y-scroll;
            for(var item:items){
                if(item.factory!=null&&cy>=y-1&&cy+item.height<=y+h+1){
                    var made=item.factory.make(x,cy,w);
                    if(made instanceof Group grp){for(var part:grp.parts)widgets.add(owner.add(part));}
                    else widgets.add(owner.add(made));
                }
                cy+=item.height+2;
            }
        }
        void removeFrom(DmStudio owner){for(var wd:widgets)owner.drop(wd);widgets.clear();}
        void draw(GuiGraphicsExtractor g,int mx,int my){
            if(items.isEmpty())return;
            g.enableScissor(x-2,y,x+w+2,y+h);
            int cy=y-scroll;
            for(var item:items){
                if(item.painter!=null&&cy+item.height>=y&&cy<=y+h)item.painter.paint(g,x,cy,w,mx,my);
                cy+=item.height+2;
            }
            g.disableScissor();
            if(total>h){int bar=Math.max(14,h*h/Math.max(1,total)),top=y+(h-bar)*scroll/Math.max(1,total-h);g.fill(x+w+3,top,x+w+5,top+bar,0x44FFFFFF);}
        }
    }
}
