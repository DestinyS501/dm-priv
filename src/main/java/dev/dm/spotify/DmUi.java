package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.*;

/**
 * DM's Feature Library look: charcoal panels, violet/cyan accents and simple cached drawing.
 * Widgets keep vanilla focus, keyboard and narration behaviour; only drawing differs.
 * The accent belongs to the interface only; HUD colours always come from each HUD's settings.
 */
final class DmUi {
    private DmUi(){}
    static final int BG=0xFF0E1015,SIDE=0xFF12151C,PANEL=0xFF171A22,RAISED=0xFF202430,RAISED_HI=0xFF292E3C,LINE=0xFF2A3040,LINE_SOFT=0x182A3040;
    static final int TEXT=0xFFEEF0FA,MUTED=0xFFA2ABC1,FAINT=0xFF838C9F;
    static final int ACCENT=0xFFB8A1FF,ACCENT_HI=0xFFD1C1FF,CYAN=0xFF6CE1D0,ACCENT_LINE=0xFF57516F;
    // Compatibility names used by existing feature controls; HUD colours keep their own settings.
    static final int PINK=ACCENT,PINK_DIM=0xFF685C91,PINK_WASH=0xFF242230,PINK_SOFT=0x889C87DD;
    static final int OK=0xFF6EE7A8,WARN=0xFFFFC15E;
    /** Flat dim behind the centred window (no blur pass) and the search/field well colour. */
    static final int SCRIM=0x99050608,FIELD=0xFF101218;
    /** The compact DM window: charcoal panel, hairline outline and a violet-to-cyan top accent. */
    static void window(GuiGraphicsExtractor g,int x,int y,int w,int h){
        round(g,x,y,w,h,BG);roundOutline(g,x,y,w,h,LINE);
        if(w>16){int mid=x+w/2;g.fill(x+6,y,mid,y+1,ACCENT);g.fill(mid,y,x+w-6,y+1,CYAN);}
    }

    static Font font(){return Minecraft.getInstance().font;}
    private static final int[][] CORNERS={{0},{0},{1,0},{2,1,0},{2,1,0,0},{3,1,1,0,0}};
    /** Small rounded panels made from a bounded number of fills; no blur or tessellation. */
    static void round(GuiGraphicsExtractor g,int x,int y,int w,int h,int color){
        if(w<=0||h<=0)return;int r=Math.min(5,Math.min(w,h)/3);
        if(r<2){g.fill(x,y,x+w,y+h,color);return;}
        for(int row=0;row<r;row++){int inset=CORNERS[r][row];g.fill(x+inset,y+row,x+w-inset,y+row+1,color);g.fill(x+inset,y+h-row-1,x+w-inset,y+h-row,color);}
        if(h>2*r)g.fill(x,y+r,x+w,y+h-r,color);
    }
    static void roundOutline(GuiGraphicsExtractor g,int x,int y,int w,int h,int color){
        if(w<=0||h<=0)return;int r=Math.min(5,Math.min(w,h)/3);
        if(r<2){g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);g.fill(x,y+1,x+1,y+h-1,color);g.fill(x+w-1,y+1,x+w,y+h-1,color);return;}
        for(int row=0;row<r;row++){
            int inset=CORNERS[r][row],next=row==0?inset+1:CORNERS[r][row-1];
            if(row==0){g.fill(x+inset,y,x+w-inset,y+1,color);g.fill(x+inset,y+h-1,x+w-inset,y+h,color);}
            else{int edge=Math.max(1,next-inset);g.fill(x+inset,y+row,x+inset+edge,y+row+1,color);g.fill(x+w-inset-edge,y+row,x+w-inset,y+row+1,color);g.fill(x+inset,y+h-row-1,x+inset+edge,y+h-row,color);g.fill(x+w-inset-edge,y+h-row-1,x+w-inset,y+h-row,color);}
        }
        g.fill(x,y+r,x+1,y+h-r,color);g.fill(x+w-1,y+r,x+w,y+h-r,color);
    }
    static String fit(String text,int width){return TextFit.fit(text,width,font()::width);}
    /** Match the actual bold glyph widths so compact page titles cannot overlap their switch. */
    static String fitBold(String text,int width){return TextFit.fit(text,width,DmUi::boldWidth);}
    static void text(GuiGraphicsExtractor g,String s,int x,int y,int color){g.text(font(),s,x,y,color,false);}
    static void bold(GuiGraphicsExtractor g,String s,int x,int y,int color){g.text(font(),Component.literal(s).withStyle(st->st.withBold(true)),x,y,color,false);}
    static int boldWidth(String s){return font().width(Component.literal(s).withStyle(st->st.withBold(true)));}
    static void centered(GuiGraphicsExtractor g,String s,int cx,int y,int color){g.text(font(),s,cx-font().width(s)/2,y,color,false);}

    /** Base for DM controls: focusable, Enter/Space activates, standard click sound and narration. */
    abstract static class Control extends AbstractWidget {
        Control(int x,int y,int w,int h,Component message){super(x,y,w,h,message);}
        abstract void press();
        @Override public void onClick(MouseButtonEvent e,boolean twice){if(active)press();}
        @Override public boolean keyPressed(KeyEvent e){
            if(active&&isFocused()&&(e.key()==InputConstants.KEY_RETURN||e.key()==InputConstants.KEY_SPACE||e.key()==InputConstants.KEY_NUMPADENTER)){
                playDownSound(Minecraft.getInstance().getSoundManager());press();return true;
            }
            return false;
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput out){defaultButtonNarrationText(out);}
        boolean hot(){return active&&(isHovered||isFocused());}
    }

    enum Kind { PRIMARY, SECONDARY, GHOST }
    static final class Button extends Control {
        private final Kind kind;private final Runnable action;private final String icon;private boolean iconOnly;
        /** Icon-only button; the name is still used for narration and tooltips. */
        static Button icon(int x,int y,int w,int h,String icon,String name,Kind kind,Runnable action){var b=new Button(x,y,w,h,name,icon,kind,action);b.iconOnly=true;b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(name)));return b;}
        Button(int x,int y,int w,int h,String label,Kind kind,Runnable action){this(x,y,w,h,label,null,kind,action);}
        Button(int x,int y,int w,int h,String label,String icon,Kind kind,Runnable action){super(x,y,w,h,Component.literal(label));this.kind=kind;this.action=action;this.icon=icon;}
        static int width(String label){return font().width(label)+16;}
        @Override void press(){if(action!=null)action.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            int fill=switch(kind){case PRIMARY->hot()?ACCENT_HI:PINK;case SECONDARY->hot()?RAISED_HI:RAISED;case GHOST->hot()?0x14FFFFFF:0;};
            if(!active)fill=kind==Kind.GHOST?0:0xFF1A1B20;
            if(fill!=0)round(g,getX(),getY(),getWidth(),getHeight(),fill);
            if(kind==Kind.SECONDARY)roundOutline(g,getX(),getY(),getWidth(),getHeight(),isFocused()?PINK:LINE);
            else if(isFocused()&&kind==Kind.GHOST)roundOutline(g,getX(),getY(),getWidth(),getHeight(),PINK_SOFT);
            String label=iconOnly?"":getMessage().getString();int color=!active?FAINT:kind==Kind.PRIMARY?0xFF181321:TEXT;
            int textW=font().width(label)+(icon==null?0:font().width(icon)+(label.isEmpty()?0:4));
            int tx=getX()+(getWidth()-textW)/2,ty=getY()+(getHeight()-8)/2;
            if(icon!=null){g.text(font(),icon,tx,ty,kind==Kind.PRIMARY?color:PINK,false);tx+=font().width(icon)+4;}
            if(label.isEmpty())return;
            g.text(font(),fit(label,getWidth()-8),tx,ty,color,false);
        }
    }

    /** Pill switch. Off = charcoal, On = violet with a white knob. */
    static class Toggle extends Control {
        private final BooleanSupplier state;private final Runnable flip;
        Toggle(int x,int y,BooleanSupplier state,Runnable flip,String label){super(x,y,28,14,Component.literal(label));this.state=state;this.flip=flip;}
        @Override void press(){flip.run();}
        @Override protected void updateWidgetNarration(NarrationElementOutput out){
            out.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE,Component.literal(getMessage().getString()+": "+(state.getAsBoolean()?"on":"off")));
        }
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            boolean on=state.getAsBoolean();int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            int track=!active?0xFF24252C:on?(hot()?ACCENT_HI:PINK):(hot()?0xFF3A3C46:0xFF30323B);
            g.fill(x+2,y,x+w-2,y+h,track);g.fill(x+1,y+1,x+2,y+h-1,track);g.fill(x+w-2,y+1,x+w-1,y+h-1,track);
            g.fill(x,y+2,x+1,y+h-2,track);g.fill(x+w-1,y+2,x+w,y+h-2,track);
            int k=h-4,kx=on?x+w-2-k:x+2;
            round(g,kx,y+2,k,k,active?0xFFFFFFFF:0xFF8C8E99);
            if(isFocused())roundOutline(g,x-1,y-1,w+2,h+2,0xAAFFFFFF);
        }
    }

    /** Accent-track slider with value text; vanilla drag and arrow-key behaviour. */
    static final class Slider extends AbstractSliderButton {
        private final double min,max,step;private final DoubleSupplier get;private final DoubleConsumer set;private final DoubleFunction<String> format;
        Slider(int x,int y,int w,double min,double max,double step,DoubleSupplier get,DoubleConsumer set,DoubleFunction<String> format,String label){
            super(x,y,w,14,Component.literal(label),(get.getAsDouble()-min)/(max-min));
            this.min=min;this.max=max;this.step=step;this.get=get;this.set=set;this.format=format;updateMessage();
        }
        double current(){double v=min+value*(max-min);return Math.max(min,Math.min(max,Math.round(v/step)*step));}
        void sync(){value=Math.max(0,Math.min(1,(get.getAsDouble()-min)/(max-min)));}
        String valueText(){sync();return format.apply(get.getAsDouble());}
        @Override protected void updateMessage(){}
        @Override protected void applyValue(){set.accept(current());}
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            sync(); // Linked range bounds and exact-size fields may update the value without rebuilding.
            int x=getX(),y=getY()+getHeight()/2-1,w=getWidth(),knob=(int)Math.round(x+3+value*(w-6));
            g.fill(x,y,x+w,y+2,0xFF34363F);g.fill(x,y,knob,y+2,active?PINK:PINK_DIM);
            boolean hot=isHovered()||isFocused();
            round(g,knob-3,y-3,7,8,hot?0xFFFFFFFF:0xFFE8E8EE);
            if(isFocused())roundOutline(g,knob-4,y-4,9,10,PINK);
        }
    }

    /** Value chooser drawn like a dropdown field; click/Enter cycles, right-click goes back. */
    static final class Choice<T> extends Control {
        private final List<T> options;private final Supplier<T> get;private final Consumer<T> set;private final Function<T,String> name;
        Choice(int x,int y,int w,List<T> options,Supplier<T> get,Consumer<T> set,Function<T,String> name,String label){
            super(x,y,w,16,Component.literal(label));this.options=options;this.get=get;this.set=set;this.name=name;
        }
        private void step(int dir){int i=options.indexOf(get.get());set.accept(options.get(Math.floorMod((i<0?0:i)+dir,options.size())));}
        @Override void press(){step(1);}
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
            if(active&&visible&&isMouseOver(e.x(),e.y())&&e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){playDownSound(Minecraft.getInstance().getSoundManager());step(-1);return true;}
            return super.mouseClicked(e,twice);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput out){
            out.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE,Component.literal(getMessage().getString()+": "+name.apply(get.get())));
        }
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            round(g,x,y,w,h,hot()?RAISED_HI:RAISED);roundOutline(g,x,y,w,h,isFocused()?PINK:LINE);
            text(g,fit(name.apply(get.get()),w-18),x+6,y+(h-8)/2,active?TEXT:FAINT);
            text(g,"▾",x+w-10,y+(h-8)/2,MUTED);
        }
    }

    /** Segmented tabs (Layout / Style). */
    static final class Tabs extends Control {
        private final List<String> names;private final IntSupplier get;private final IntConsumer set;private int hover=-1;
        Tabs(int x,int y,int w,List<String> names,IntSupplier get,IntConsumer set){super(x,y,w,18,Component.literal("Sections"));this.names=names;this.get=get;this.set=set;}
        @Override void press(){set.accept((get.getAsInt()+1)%names.size());}
        @Override public void onClick(MouseButtonEvent e,boolean twice){
            int i=(int)((e.x()-getX())*names.size()/Math.max(1,getWidth()));set.accept(Math.max(0,Math.min(names.size()-1,i)));
        }
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight(),n=names.size();
            round(g,x,y,w,h,RAISED);hover=isHovered?(int)((mx-x)*n/Math.max(1,w)):-1;
            for(int i=0;i<n;i++){
                int a=x+i*w/n,b=x+(i+1)*w/n;boolean on=i==get.getAsInt();
                if(on)round(g,a+1,y+1,b-a-2,h-2,PINK);else if(i==hover)round(g,a+1,y+1,b-a-2,h-2,0x14FFFFFF);
                centered(g,names.get(i),(a+b)/2,y+(h-8)/2,on?0xFF181321:MUTED);
            }
            if(isFocused())roundOutline(g,x-1,y-1,w+2,h+2,PINK_SOFT);
        }
    }

    /** A clickable list row: label, optional value text and a chevron. Used for sub-pages. */
    static final class Link extends Control {
        private final String label,detail;private final Supplier<String> value;private final Runnable action;
        Link(int x,int y,int w,int h,String label,String detail,Supplier<String> value,Runnable action){super(x,y,w,h,Component.literal(label));this.label=label;this.detail=detail;this.value=value;this.action=action;}
        @Override void press(){if(action!=null)action.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            round(g,x,y,w,h,hot()?RAISED_HI:RAISED);if(isFocused())roundOutline(g,x,y,w,h,PINK);
            String v=value==null?"":value.get();int vw=v.isEmpty()?0:font().width(v)+6;
            boolean two=detail!=null&&!detail.isEmpty()&&h>=24;
            text(g,fit(label,w-24-vw),x+8,two?y+5:y+(h-8)/2,active?TEXT:FAINT);
            if(two)text(g,fit(detail,w-24-vw),x+8,y+16,FAINT);
            if(!v.isEmpty())text(g,v,x+w-16-font().width(v),y+(h-8)/2,MUTED);
            text(g,"›",x+w-10,y+(h-8)/2,active?PINK:FAINT);
        }
    }

    /** Colour swatch button; outlined in the accent when it is the current colour. */
    static final class Swatch extends Control {
        private final int rgb;private final IntSupplier current;private final IntConsumer pick;
        Swatch(int x,int y,int size,int rgb,IntSupplier current,IntConsumer pick){super(x,y,size,size,Component.literal(hex(rgb)));this.rgb=rgb;this.current=current;this.pick=pick;}
        @Override void press(){pick.accept(rgb);}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            boolean on=(current.getAsInt()&0xFFFFFF)==(rgb&0xFFFFFF);
            if(on||hot())roundOutline(g,getX()-2,getY()-2,getWidth()+4,getHeight()+4,on?PINK:0x88FFFFFF);
            round(g,getX(),getY(),getWidth(),getHeight(),0xFF000000|rgb);
        }
    }
    /** Text field with DM styling (the vanilla box draws without its border on our background). */
    static EditBox field(int x,int y,int w,String narration,String value,int maxLength,Consumer<String> responder){
        var box=new EditBox(font(),x+4,y+4,w-8,10,Component.literal(narration));
        box.setBordered(false);box.setMaxLength(maxLength);box.setValue(value);box.setTextColor(TEXT);if(responder!=null)box.setResponder(responder);
        return box;
    }
    static void fieldBackground(GuiGraphicsExtractor g,EditBox box,boolean valid){
        int x=box.getX()-4,y=box.getY()-4,w=box.getWidth()+8,h=18;
        round(g,x,y,w,h,FIELD);roundOutline(g,x,y,w,h,!valid?0xFFFF6B6B:box.isFocused()?PINK:LINE);
    }
    static int parseHex(String text,int fallback){
        String t=text==null?"":text.trim();
        return t.matches("#?[0-9a-fA-F]{6}")?Integer.parseInt(t.replace("#",""),16):fallback;
    }
    static String hex(int rgb){return String.format(java.util.Locale.ROOT,"#%06X",rgb&0xFFFFFF);}
}
