package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import java.util.function.*;

/**
 * Feature page shown inside the same compact centred window as /dm: Back, breadcrumb, title and
 * the feature's own switch in the header; settings in a scrolling column, with the page's details
 * (notes, links, position, Apply/Revert) in a docked side column when the window is wide enough
 * or appended below the settings when it is not.
 * Back (button or Escape) returns to the exact screen instance that opened the page, so the
 * library's category, search, scroll position and selection are preserved.
 * Widgets are created once per layout; smooth scrolling only moves them and draws them clipped.
 */
abstract class DmStudio extends Screen {
    protected final Screen parent;
    protected final DmHome.Category section;
    /** True when the details column is docked beside the settings (wide windows). */
    protected boolean inspectorOpen=true;
    protected int contentTop,workX,workY,workW,workH,inspX,inspY,inspW,inspH,footX,footY,footW;
    protected DmLibraryLayout.Rect window=new DmLibraryLayout.Rect(0,0,1,1);
    protected final Form work=new Form(),inspector=new Form();
    private final List<AbstractWidget> chrome=new ArrayList<>();
    private String crumbLabel="",titleLabel="",infoLabel="";
    private int infoY,titleX,toggleX=-1;
    private boolean mouseFocus;
    private Form draggingBar;
    private double barGrab;

    DmStudio(String title,DmHome.Category section){
        super(Component.literal(title));
        var current=Minecraft.getInstance().gui.screen();
        this.parent=current instanceof DmHome||current instanceof DmStudio?current:null;
        // Keep the originating feature category when opening a nested page.
        this.section=current instanceof DmHome h&&h.category()!=null?h.category():current instanceof DmStudio s?s.section:section;
    }
    /** Opens a DM page on the next tick, after any chat screen closes; its parent is the current DM screen. */
    static void show(Supplier<? extends Screen> page){var mc=Minecraft.getInstance();mc.schedule(()->mc.gui.setScreen(page.get()));}

    // ---- page contract -------------------------------------------------------------------------
    String subtitle(){return "";}
    /** Optional feature switch shown in the page header. */
    BooleanSupplier enabledState(){return null;}
    Runnable enabledToggle(){return null;}
    /** Fill the settings and/or details forms. Called on every (re)layout. */
    abstract void build();
    /** Custom drawing in the reserved top of the settings column ({@link #workTop()}). */
    void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){}
    /** Retained for page compatibility; the details column now docks automatically by width. */
    boolean compactDrawerDefaultOpen(){return true;}
    /** Called before leaving through Back/Escape/close; return false to stay. */
    boolean beforeLeave(Runnable leave){return true;}

    @Override protected final void init(){
        chrome.clear();
        window=DmLibraryLayout.window(width,height);
        work.clear();inspector.clear();
        if(chromeless()){build();afterBuild();return;}
        String sub=subtitle();int infoH=sub.isEmpty()||window.h()<170?0:10;
        var page=DmLibraryLayout.page(window,inspectorFooter(),infoH);
        inspectorOpen=page.twoColumn();
        workX=page.work().x();workY=page.work().y();workW=page.work().w();workH=page.work().h();contentTop=workY;
        inspX=page.side().x();inspY=page.side().y();inspW=page.side().w();inspH=page.side().h();
        footX=page.footer().x();footY=page.footer().y();footW=page.footer().w();
        work.width=workW-Form.GUTTER;inspector.width=inspectorOpen?inspW-12-Form.GUTTER:work.width;
        infoY=page.info().y();infoLabel=infoH>0?DmUi.fit(sub,page.info().w()):"";
        var header=page.header();
        widget(new DmUi.Button(header.x()+6,header.y()+4,42,18,"Back","‹",DmUi.Kind.GHOST,this::back));
        widget(DmUi.Button.icon(header.right()-22,header.y()+4,18,18,"×","Close",DmUi.Kind.GHOST,this::closeAll));
        var state=enabledState();var toggle=enabledToggle();toggleX=-1;
        if(state!=null&&toggle!=null){
            toggleX=header.right()-58;
            widget(new DmUi.Toggle(toggleX,header.y()+6,state,()->{toggle.run();rebuildWidgets();},getTitle().getString()+" enabled"));
        }
        int titleRight=(toggleX>0?toggleX-26:header.right()-28);
        var crumbs=crumbs();String path=crumbs.size()>2?String.join(" › ",crumbs.subList(1,crumbs.size()-1))+" › ":"";
        int room=Math.max(1,titleRight-(header.x()+54));
        String title=getTitle().getString();int titleW=DmUi.boldWidth(title);
        if(titleW>=room){crumbLabel="";titleLabel=DmUi.fitBold(title,room);}
        else{crumbLabel=DmUi.fit(path,room-titleW);titleLabel=title;}
        titleX=header.x()+54+DmUi.font().width(crumbLabel);
        int chromeBefore=chrome.size();
        build();
        if(inspectorOpen&&inspector.isEmpty()&&inspectorFooter()==0){
            // No details for this page: settings take the full width (rebuilt so notes wrap correctly).
            for(var w:chrome.subList(chromeBefore,chrome.size()))removeWidget(w);
            chrome.subList(chromeBefore,chrome.size()).clear();
            inspectorOpen=false;workW=window.w()-16;work.clear();work.width=workW-Form.GUTTER;
            build();
        }
        if(!inspectorOpen&&!inspector.isEmpty()){work.append(inspectorTitle(),inspector);inspector.clear();}
        work.place(this,workX,workY+workTop(),workW,workH-workTop());
        if(inspectorOpen)inspector.place(this,inspX+6,inspY+20,inspW-12,inspH-24);
        afterBuild();
    }
    /** Height reserved for always-visible buttons (Apply/Revert) at {@link #footY}. */
    int inspectorFooter(){return 0;}
    /** True while a page takes over the whole screen (explicit Move & resize editing). */
    boolean chromeless(){return false;}
    /** Extra vertical space reserved at the top of the settings column (previews). */
    int workTop(){return 0;}
    void afterBuild(){}
    protected <T extends AbstractWidget> T widget(T w){chrome.add(addRenderableWidget(w));return w;}

    // ---- navigation -----------------------------------------------------------------------------
    List<String> crumbs(){
        var list=new ArrayList<String>();
        if(parent instanceof DmStudio s)list.addAll(s.crumbs());
        else if(parent instanceof DmHome h){list.add("DM");list.add(h.categoryTitle());}
        else{list.add("DM");if(section!=null)list.add(section.title);}
        list.add(getTitle().getString());
        return list;
    }
    void back(){
        if(!beforeLeave(this::leaveBack))return;
        leaveBack();
    }
    private void leaveBack(){
        var mc=Minecraft.getInstance();
        if(parent!=null)mc.gui.setScreen(parent);else DmHome.openNow(section);
    }
    void closeAll(){Runnable go=()->Minecraft.getInstance().gui.setScreen(null);if(beforeLeave(go))go.run();}
    /** Opens a child page whose Back returns here with this page's state intact. */
    void open(Supplier<? extends Screen> page){var mc=Minecraft.getInstance();mc.gui.setScreen(page.get());}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(KeyEvent e){
        int k=e.key();
        if(k==InputConstants.KEY_ESCAPE){back();return true;}
        if(!chromeless()&&!(getFocused() instanceof EditBox)){
            Form target=inspectorOpen&&inspector.owns(getFocused())?inspector:work;
            if(k==InputConstants.KEY_PAGEDOWN||k==InputConstants.KEY_PAGEUP){target.page(k==InputConstants.KEY_PAGEDOWN?1:-1);return true;}
            if(k==InputConstants.KEY_HOME||k==InputConstants.KEY_END){target.jump(k==InputConstants.KEY_HOME?0:Double.MAX_VALUE);return true;}
        }
        return super.keyPressed(e);
    }
    @Override public boolean isPauseScreen(){return false;}

    // ---- drawing --------------------------------------------------------------------------------
    void drawChromeless(GuiGraphicsExtractor g,int mx,int my,float delta){}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(chromeless())super.extractBackground(g,mx,my,delta);else g.fill(0,0,width,height,DmUi.SCRIM);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(chromeless()){drawChromeless(g,mx,my,delta);super.extractRenderState(g,mx,my,delta);return;}
        long now=System.nanoTime();work.advance(now);inspector.advance(now);
        DmUi.window(g,window.x(),window.y(),window.w(),window.h());
        int hy=window.y()+9;
        if(!crumbLabel.isEmpty())DmUi.text(g,crumbLabel,window.x()+54,hy,DmUi.FAINT);
        DmUi.bold(g,titleLabel,titleX,hy,DmUi.TEXT);
        var state=enabledState();
        if(toggleX>0&&state!=null){boolean on=state.getAsBoolean();String s=on?"On":"Off";DmUi.text(g,s,toggleX-5-DmUi.font().width(s),hy,on?DmUi.OK:DmUi.FAINT);}
        g.fill(window.x()+1,window.y()+DmLibraryLayout.HEADER,window.right()-1,window.y()+DmLibraryLayout.HEADER+1,DmUi.LINE);
        if(!infoLabel.isEmpty())DmUi.text(g,infoLabel,window.x()+8,infoY,DmUi.MUTED);
        if(inspectorOpen){
            int bottom=inspectorFooter()>0?footY+inspectorFooter():inspY+inspH;
            DmUi.round(g,inspX,inspY,inspW,bottom-inspY,DmUi.PANEL);
            DmUi.text(g,DmUi.fit(inspectorTitle().toUpperCase(Locale.ROOT),inspW-12),inspX+6,inspY+7,DmUi.ACCENT);
            if(inspectorFooter()>0)g.fill(inspX+6,footY-1,inspX+inspW-6,footY,DmUi.LINE);
        }else if(inspectorFooter()>0)g.fill(footX,footY-1,footX+footW,footY,DmUi.LINE);
        drawWorkspace(g,mx,my,delta);
        work.draw(g,mx,my,delta);
        if(inspectorOpen)inspector.draw(g,mx,my,delta);
        super.extractRenderState(g,mx,my,delta);
        drawOverlay(g,mx,my,delta);
    }
    String inspectorTitle(){return "Details";}
    void drawOverlay(GuiGraphicsExtractor g,int mx,int my,float delta){}

    // ---- input: scrolling, clipped hit-testing and focus reveal --------------------------------
    @Override public boolean mouseScrolled(double mx,double my,double h,double v){
        if(!chromeless()){
            if(inspectorOpen&&inspector.viewport().contains(mx,my)){if(inspector.scroll(v))return true;}
            else if(work.viewport().contains(mx,my)&&work.scroll(v))return true;
        }
        return super.mouseScrolled(mx,my,h,v);
    }
    /** Form controls scrolled outside their visible region never receive clicks. */
    @Override public Optional<GuiEventListener> getChildAt(double mx,double my){
        for(var child:children()){
            if(!child.isMouseOver(mx,my))continue;
            if(work.owns(child)&&!work.viewport().contains(mx,my))continue;
            if(inspector.owns(child)&&!inspector.viewport().contains(mx,my))continue;
            return Optional.of(child);
        }
        return Optional.empty();
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(!chromeless()&&e.button()==InputConstants.MOUSE_BUTTON_LEFT){
            for(var form:inspectorOpen?List.of(work,inspector):List.of(work)){
                if(form.barContains(e.x(),e.y())){draggingBar=form;barGrab=form.grab(e.y());form.dragBar(e.y(),barGrab);return true;}
            }
        }
        mouseFocus=true;
        try{return super.mouseClicked(e,twice);}finally{mouseFocus=false;}
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(draggingBar!=null){draggingBar.dragBar(e.y(),barGrab);return true;}
        return super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(draggingBar!=null){draggingBar=null;return true;}
        return super.mouseReleased(e);
    }
    /** Keyboard focus (Tab/arrows) scrolls the owning form so the focused control is fully visible. */
    @Override public void setFocused(GuiEventListener child){
        super.setFocused(child);
        if(mouseFocus||!(child instanceof AbstractWidget w))return;
        if(work.owns(w))work.reveal(w);else if(inspector.owns(w))inspector.reveal(w);
    }
    /** Re-place both forms (after a value change that alters other rows' values). */
    void layoutForms(){
        work.removeFrom(this);inspector.removeFrom(this);
        if(chromeless())return;
        work.place(this,workX,workY+workTop(),workW,workH-workTop());
        if(inspectorOpen)inspector.place(this,inspX+6,inspY+20,inspW-12,inspH-24);
    }
    /** Full rebuild keeping scroll positions (used when a control changes the set of rows). */
    void refresh(){rebuildWidgets();}
    <T extends AbstractWidget> T addChild(T w){return addWidget(w);}
    void drop(GuiEventListener w){removeWidget(w);}

    // ---- forms ----------------------------------------------------------------------------------
    /**
     * A vertical list of labelled controls that scrolls smoothly within its region. Controls are
     * created once per layout, including partially visible ones; scrolling moves them by whole
     * pixels and draws the fractional remainder with a translation, clipped to the region.
     */
    static final class Form {
        interface Factory { AbstractWidget make(int x,int y,int w); }
        interface Painter { void paint(GuiGraphicsExtractor g,int x,int y,int w,int mx,int my); }
        record Item(int height,Painter painter,Factory factory,int controlOffset,boolean fullWidth) {}
        private record Placed(AbstractWidget widget,int offset) {}
        static final int GUTTER=DmLibraryLayout.GUTTER,SPACING=2;
        private final List<Item> items=new ArrayList<>();
        private final List<Placed> widgets=new ArrayList<>();
        private final Set<GuiEventListener> owned=Collections.newSetFromMap(new IdentityHashMap<>());
        private final DmScrollMotion motion=new DmScrollMotion();
        private int x,y,w,h,total,shown;
        void clear(){items.clear();widgets.clear();owned.clear();}
        boolean isEmpty(){return items.isEmpty();}
        Form add(int height,Painter painter,Factory factory,int controlOffset,boolean fullWidth){items.add(new Item(height,painter,factory,controlOffset,fullWidth));return this;}
        Form header(String text){
            boolean first=items.isEmpty();String label=text.toUpperCase(Locale.ROOT);
            return add(first?14:22,(g,x,y,w,mx,my)->{int ty=y+(first?2:10);if(!first)g.fill(x,y+4,x+w,y+5,DmUi.LINE_SOFT);DmUi.text(g,DmUi.fit(label,w),x,ty,DmUi.ACCENT);},null,0,true);
        }
        /** Region width known at build time, so wrapped notes reserve the right height. */
        int width=180;
        Form note(String text){return wrapped(text,width,DmUi.FAINT);}
        /** Wrapped note whose height follows the region width given at build time. */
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
            String bounds=format.apply(min)+" – "+format.apply(max);
            return add(30,(g,x,y,w,mx,my)->{
                    String v=ref[0]==null?format.apply(get.getAsDouble()):ref[0].valueText();
                    DmUi.text(g,DmUi.fit(label,w-DmUi.font().width(v)-8),x,y+2,DmUi.TEXT);DmUi.text(g,v,x+w-DmUi.font().width(v),y+2,DmUi.MUTED);
                },
                (x,y,w)->{ref[0]=new DmUi.Slider(x,y+13,w,min,max,step,get,set,format,label);ref[0].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(label+" · range "+bounds+" · arrow keys adjust")));return ref[0];},0,true);
        }
        <T> Form choice(String label,List<T> options,Supplier<T> get,Consumer<T> set,Function<T,String> name){
            return add(30,(g,x,y,w,mx,my)->DmUi.text(g,DmUi.fit(label,w),x,y+2,DmUi.TEXT),(x,y,w)->new DmUi.Choice<>(x,y+12,w,options,get,set,name,label),0,true);
        }
        Form button(String label,DmUi.Kind kind,Runnable action){return add(24,null,(x,y,w)->new DmUi.Button(x,y+2,w,18,label,kind,action),0,true);}
        Form buttons(String a,DmUi.Kind ka,Runnable ra,String b,DmUi.Kind kb,Runnable rb){
            return add(24,null,(x,y,w)->new Group(new DmUi.Button(x,y+2,(w-4)/2,18,a,ka,ra),new DmUi.Button(x+(w-4)/2+4,y+2,w-(w-4)/2-4,18,b,kb,rb)),0,true);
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
        /** Appends another form's rows under a section header (single-column windows). */
        Form append(String title,Form other){
            if(other.items.isEmpty())return this;
            if(title!=null&&!title.isEmpty()){if(!items.isEmpty())gap(4);header(title);}
            items.addAll(other.items);return this;
        }

        /** Several widgets placed by one factory (button pairs, swatch rows). */
        static final class Group extends AbstractWidget {
            final List<AbstractWidget> parts;
            Group(AbstractWidget... parts){super(0,0,0,0,Component.empty());this.parts=List.of(parts);}
            Group(List<? extends AbstractWidget> parts){super(0,0,0,0,Component.empty());this.parts=List.copyOf(parts);}
            @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){}
            @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out){}
        }
        int contentHeight(){int t=0;for(var i:items)t+=i.height+SPACING;return Math.max(0,t-SPACING);}
        DmLibraryLayout.Rect viewport(){return new DmLibraryLayout.Rect(x,y,w,h);}
        int maxScroll(){return Math.max(0,total-h);}
        boolean overflowing(){return total>h;}
        double position(){return motion.position();}
        double target(){return motion.target();}
        boolean owns(GuiEventListener listener){return listener!=null&&owned.contains(listener);}
        /** Wheel/trackpad input (fractional amounts kept); false when nothing can move. */
        boolean scroll(double v){
            if(!overflowing()||v==0||!Double.isFinite(v))return false;
            double before=motion.target();motion.wheel(v);return motion.target()!=before;
        }
        void page(int dir){if(overflowing())motion.wheel(-dir*Math.max(1,h-24)/32.0);}
        void jump(double to){motion.jump(to);reposition();}
        void place(DmStudio owner,int x,int y,int w,int h){
            this.x=x;this.y=y;this.w=Math.max(1,w);this.h=Math.max(0,h);total=contentHeight();
            motion.limit(maxScroll());widgets.clear();owned.clear();
            int s=(int)Math.floor(motion.position()),cw=Math.max(1,this.w-GUTTER),cy=0;shown=s;
            for(var item:items){
                if(item.factory!=null&&owner!=null){
                    var made=item.factory.make(x,y+cy-s,cw);
                    for(var part:made instanceof Group grp?grp.parts:List.of(made)){
                        widgets.add(new Placed(owner.addChild(part),part.getY()-y+s));owned.add(part);
                    }
                }
                cy+=item.height+SPACING;
            }
        }
        void removeFrom(DmStudio owner){for(var p:widgets)owner.drop(p.widget);widgets.clear();owned.clear();}
        /** Advances smooth scrolling; existing controls move only when the whole pixel changes. */
        boolean advance(long now){motion.advance(now);return reposition();}
        private boolean reposition(){
            int s=(int)Math.floor(motion.position());if(s==shown)return false;
            shown=s;for(var p:widgets)p.widget.setY(y+p.offset-s);return true;
        }
        void reveal(AbstractWidget widget){
            for(var p:widgets)if(p.widget==widget){
                double next=DmScrollMotion.reveal(motion.position(),p.offset,widget.getHeight(),h);
                if(next!=motion.position()){motion.jump(next);reposition();}
                return;
            }
        }
        // Scrollbar: a 3px track in the reserved gutter; the thumb follows the fractional position.
        private int thumb(){return Math.min(h,Math.max(12,(int)((long)h*h/Math.max(1,total))));}
        private int thumbTop(){return y+(int)Math.round((h-thumb())*motion.position()/Math.max(1,maxScroll()));}
        boolean barContains(double mx,double my){return overflowing()&&mx>=x+w-GUTTER+1&&mx<x+w+1&&my>=y&&my<y+h;}
        double grab(double my){int top=thumbTop();return my>=top&&my<top+thumb()?my-top:thumb()/2d;}
        void dragBar(double my,double grab){motion.jump((my-y-grab)*maxScroll()/Math.max(1,h-thumb()));reposition();}
        void draw(GuiGraphicsExtractor g,int mx,int my,float delta){
            if(items.isEmpty()||h<=0)return;
            boolean inside=mx>=x&&mx<x+w&&my>=y&&my<y+h;int px=inside?mx:-10000,py=inside?my:-10000;
            int s=shown,cw=Math.max(1,w-GUTTER);
            g.enableScissor(x-2,y,x+w,y+h);
            var pose=g.pose();pose.pushMatrix();pose.translate(0f,(float)-(motion.position()-s));
            int cy=y-s;
            for(var item:items){
                if(item.painter!=null&&cy+item.height>=y-1&&cy<=y+h)item.painter.paint(g,x,cy,cw,px,py);
                cy+=item.height+SPACING;
            }
            for(var p:widgets){var wd=p.widget;if(wd.getY()+wd.getHeight()>=y-1&&wd.getY()<=y+h)wd.extractRenderState(g,px,py,delta);}
            pose.popMatrix();
            g.disableScissor();
            if(overflowing()){
                int bx=x+w-4,top=thumbTop();boolean hot=barContains(mx,my);
                g.fill(bx,y,bx+3,y+h,DmUi.LINE);g.fill(bx,top,bx+3,top+thumb(),hot?DmUi.ACCENT:DmUi.CYAN);
            }
        }
    }
}
