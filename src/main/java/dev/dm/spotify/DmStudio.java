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
 * Feature Library page used by every screen below /dm: category tabs across the top,
 * Back + breadcrumb, a workspace and optional contextual controls on the right.
 * Back (button or Escape) returns to the exact screen instance that opened the page, so its
 * category, scroll position and selection are preserved. Narrow windows wrap the tabs
 * and let the inspector be hidden. Flat fills only; widgets are rebuilt only on
 * layout or scroll changes, never per frame.
 */
abstract class DmStudio extends Screen {
    static final int HEADER_H=26,GAP=8;
    protected final Screen parent;
    protected final DmHome.Category section;
    protected boolean inspectorOpen=true;
    private boolean inspectorTouched;
    private String breadcrumbLabel="";
    protected int contentTop,workX,workY,workW,workH,inspX,inspY,inspW,inspH;
    /** The page's window in screen coordinates: centred for settings pages, the whole screen for HUD editors. */
    protected DmLibraryLayout.Rect win=new DmLibraryLayout.Rect(0,0,1,1);
    /** Opened by its own command: no category tabs, and leaving closes the screen. */
    protected boolean standalone;
    protected final Form work=new Form(),inspector=new Form();
    private final List<AbstractWidget> chrome=new ArrayList<>();

    /** Set just before a /dm <name> gui command opens a page; the next page built becomes standalone. */
    private static long standaloneUntil;
    static void nextStandalone(){standaloneUntil=System.currentTimeMillis()+3000;}
    DmStudio(String title,DmHome.Category section){
        super(Component.literal(title));
        if(System.currentTimeMillis()<standaloneUntil){standalone=true;standaloneUntil=0;}
        var current=Minecraft.getInstance().gui.screen();
        this.parent=current instanceof DmHome||current instanceof DmStudio?current:null;
        // Keep the originating feature category when opening a nested page.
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
    /** False for pages that need the whole game area (HUD placement). */
    boolean windowed(){return true;}
    boolean compact(){return win.w()<560||win.h()<250;}
    boolean narrowInspector(){return win.w()<460;}
    int inspectorWidth(){return compact()?Math.min(165,Math.max(130,win.w()*2/5)):Math.max(150,Math.min(190,win.w()/4));}
    int titleHeight(){return 30;}

    @Override protected final void init(){
        chrome.clear();
        win=windowed()?DmLibraryLayout.window(width,height):new DmLibraryLayout.Rect(0,0,width,height);
        int fx=win.x(),fy=win.y(),fw=win.w(),right=win.right(),bottom=win.bottom();
        boolean compact=compact();
        if(compact&&!inspectorTouched)inspectorOpen=compactDrawerDefaultOpen();
        var categories=standalone?new DmHome.Category[0]:DmHome.Category.values();
        var tabs=DmLibraryLayout.tabs(fx,fw,fy+HEADER_H+3,java.util.Arrays.stream(categories).mapToInt(c->DmUi.font().width(c.title)).toArray());
        int top=tabs.bottom()+6;contentTop=top;
        int iw=inspectorWidth();
        // The inspector always docks (never overlaps the workspace); Hide gives the workspace its width.
        boolean roomy=!compact;
        var layout=DmLibraryLayout.studio(win,top,titleHeight(),iw,inspectorOpen,roomy,windowed());
        var wr=layout.work();workX=wr.x();workY=wr.y();workW=wr.w();workH=wr.h();
        var ir=layout.inspector()!=null?layout.inspector():DmLibraryLayout.studio(win,top,titleHeight(),iw,true,roomy,windowed()).inspector();
        inspW=ir.w();inspX=ir.x();inspY=ir.y();inspH=ir.h();
        work.clear();inspector.clear();work.width=workW;inspector.width=inspW-16;
        breadcrumbLabel=DmUi.fit(String.join(" / ",crumbs()),Math.max(1,fw-GAP-154));
        if(chromeless()){build();afterBuild();return;}
        widget(new DmUi.Button(fx+GAP,fy+4,42,18,"Back","<",DmUi.Kind.SECONDARY,this::back));
        widget(DmUi.Button.icon(right-24,fy+4,18,18,"x","Close",DmUi.Kind.GHOST,this::closeAll));
        widget(new DmUi.Button(right-90,fy+4,60,18,inspectorOpen?"Hide panel":"Settings",DmUi.Kind.GHOST,()->{inspectorOpen=!inspectorOpen;inspectorTouched=true;rebuildWidgets();}));
        for(int i=0;i<categories.length;i++){var c=categories[i];widget(new DmHome.CategoryTab(tabs.items().get(i),c,()->c==section,()->navigate(c)));}
        var state=enabledState();var toggle=enabledToggle();
        if(state!=null&&toggle!=null){
            int tx=workX+workW-30;
            chrome.add(addRenderableWidget(new DmUi.Toggle(tx,top+9,state,()->{toggle.run();rebuildWidgets();},getTitle().getString()+" enabled")));
        }
        build();
        work.place(this,workX,workY+workTop(),workW,workH-workTop());
        if(inspectorOpen)inspector.place(this,inspX+8,inspY+24,inspW-16,inspH-30-inspectorFooter());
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

    // ---- navigation -----------------------------------------------------------------------------
    List<String> crumbs(){
        var list=new ArrayList<String>();
        if(parent instanceof DmStudio s)list.addAll(s.crumbs());
        else if(parent instanceof DmHome h){list.add("DM");list.add(h.categoryTitle());}
        else if(standalone)list.add("DM");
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
        if(parent!=null)mc.gui.setScreen(parent);else if(standalone)mc.gui.setScreen(null);else DmHome.openNow(section);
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
        int fx=win.x(),fy=win.y(),right=win.right();
        if(windowed())DmUi.window(g,width,height,win);
        else{g.fill(0,0,width,height,DmUi.BG);g.fill(14,0,width/2,1,DmUi.ACCENT);g.fill(width/2,0,width-14,1,DmUi.CYAN);}
        g.fill(fx+1,contentTop-3,right-1,contentTop-2,DmUi.LINE);
        // Header with breadcrumb.
        g.fill(fx+1,fy+HEADER_H-1,right-1,fy+HEADER_H,DmUi.LINE_SOFT);
        int bx=fx+GAP+50;
        DmUi.text(g,breadcrumbLabel,bx,fy+9,DmUi.MUTED);
        // Page title row.
        int ty=contentTop+6;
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
        super.extractRenderState(g,mx,my,delta);
        drawOverlay(g,mx,my,delta);
    }
    String inspectorTitle(){return "Controls";}
    /** Windowed pages skip vanilla's menu background; {@link DmUi#window} dims the game in one fill. */
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){if(!windowed())super.extractBackground(g,mx,my,delta);}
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
        private int x,y,w,h,scroll,total,hintHeight;
        private DmStudio owner;
        void clear(){items.clear();widgets.clear();}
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
        String scrollHint(){return total<=h?"":scroll<total-h?"Scroll for more ↓":"Scroll back ↑";}
        boolean scroll(double v){
            if(total<=h||v==0)return false;
            int next=Math.max(0,Math.min(total-h,scroll-(int)Math.signum(v)*20));
            if(next==scroll)return false;scroll=next;return true;
        }
        void place(DmStudio owner,int x,int y,int w,int h){
            this.owner=owner;this.x=x;this.y=y;this.w=w;total=contentHeight();
            int available=Math.max(0,h);
            // Reserve the cue outside the clipped controls, including above Apply/Revert footers.
            hintHeight=total>available&&available>=48?14:0;
            this.h=Math.max(0,available-hintHeight);scroll=Math.max(0,Math.min(scroll,Math.max(0,total-this.h)));
            int cy=y-scroll;
            for(var item:items){
                if(item.factory!=null&&cy>=y-1&&cy+item.height<=y+this.h+1){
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
            if(total>h&&h>0){
                int bar=Math.min(h,Math.max(14,h*h/Math.max(1,total))),top=y+(h-bar)*scroll/Math.max(1,total-h);
                g.fill(x+w+3,y,x+w+7,y+h,DmUi.LINE);
                g.fill(x+w+3,top,x+w+7,top+bar,DmUi.CYAN);
                if(hintHeight>0){
                    g.fill(x,y+h+1,x+w,y+h+2,DmUi.LINE);
                    DmUi.text(g,DmUi.fit(scrollHint(),w),x,y+h+4,DmUi.CYAN);
                }
            }
        }
    }
}
