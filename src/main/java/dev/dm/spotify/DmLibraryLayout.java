package dev.dm.spotify;

import java.util.*;

/** Screen-space geometry shared by the native library and its input checks. No game state. */
final class DmLibraryLayout {
    record Rect(int x,int y,int w,int h){
        int right(){return x+w;}int bottom(){return y+h;}
        boolean contains(double mx,double my){return mx>=x&&mx<right()&&my>=y&&my<bottom();}
        Rect intersect(Rect other){int left=Math.max(x,other.x),top=Math.max(y,other.y);return new Rect(left,top,Math.max(0,Math.min(right(),other.right())-left),Math.max(0,Math.min(bottom(),other.bottom())-top));}
    }
    record Tabs(List<Rect> items,int bottom){}
    /**
     * The centred DM window for a scaled screen: about 78% x 80%, capped so large displays don't get a huge
     * menu, and nearly the whole screen when the GUI is small (high GUI scale or a small game window).
     */
    static Rect window(int sw,int sh){
        int w=sw<=520?sw-8:Math.min(sw-16,Math.clamp(Math.round(sw*0.78f),512,760));
        int h=sh<=300?sh-8:Math.min(sh-16,Math.clamp(Math.round(sh*0.80f),292,460));
        w=Math.max(1,Math.min(sw,w));h=Math.max(1,Math.min(sh,h));
        return new Rect((sw-w)/2,(sh-h)/2,w,h);
    }
    static Tabs tabs(int width,int top,int[] textWidths){return tabs(0,width,top,textWidths);}
    /** Category tabs wrapped inside a region starting at {@code left}. */
    static Tabs tabs(int left,int width,int top,int[] textWidths){
        int margin=8,gap=4,x=left+margin,y=top,row=20;var items=new ArrayList<Rect>();
        for(int tw:textWidths){
            int w=Math.min(Math.max(1,width-2*margin),Math.max(30,tw+26));
            if(x>left+margin&&x+w>left+width-margin){x=left+margin;y+=row+gap;}
            items.add(new Rect(x,y,w,row));x+=w+gap;
        }
        return new Tabs(List.copyOf(items),textWidths.length==0?top:y+row);
    }
    /** Workspace and docked inspector of a settings page inside {@code win}; the inspector is null when hidden. */
    record Studio(Rect work,Rect inspector){}
    static Studio studio(Rect win,int top,int titleHeight,int inspectorWidth,boolean inspectorOpen,boolean roomy,boolean windowed){
        int gap=8,right=win.right(),bottom=win.bottom();
        int workX=win.x()+gap,workY=top+titleHeight;
        int workW=Math.max(24,right-workX-gap-(inspectorOpen?inspectorWidth+gap:0)),workH=Math.max(1,bottom-workY-gap);
        int edge=roomy?gap:windowed?1:0,inspY=top+4;
        var inspector=inspectorOpen?new Rect(right-inspectorWidth-edge,inspY,inspectorWidth,Math.max(1,bottom-inspY-(roomy?gap:windowed?2:0))):null;
        return new Studio(new Rect(workX,workY,workW,workH),inspector);
    }
    record Grid(Rect area,int columns,int rows,int cardW,int cardH,int gap,int count,int scroll){
        int totalRows(){return (count+columns-1)/columns;}
        int contentHeight(){return totalRows()==0?0:totalRows()*(cardH+gap)-gap;}
        int maxScroll(){return Math.max(0,contentHeight()-area.h);}
        int first(){int row=scroll/(cardH+gap);if(scroll%(cardH+gap)>=cardH)row++;return Math.min(count,row*columns);}
        int visible(){int lastRow=Math.min(totalRows(),(scroll+area.h+cardH+gap-1)/(cardH+gap));return Math.max(0,Math.min(lastRow*columns,count)-first());}
        Rect card(int index){return new Rect(area.x+index%columns*(cardW+gap),area.y+index/columns*(cardH+gap)-scroll,cardW,cardH);}
        Rect cell(int slot){return card(first()+slot);}
    }
    static Grid cards(int width,int height,int top,int count,int requestedScroll){return cards(new Rect(0,0,width,height),top,count,requestedScroll);}
    /** Feature cards inside {@code frame}, from absolute y {@code top} down to a 20px footer. */
    static Grid cards(Rect frame,int top,int count,int requestedScroll){
        int width=frame.w,height=frame.h;
        int margin=width<420?8:14,gap=8,aw=Math.max(1,width-2*margin),ah=Math.max(1,frame.bottom()-20-top);
        int cols=Math.clamp((aw+gap)/(148+gap),1,3),desired=height<300?78:108;
        int rows=Math.max(1,(ah+gap)/(desired+gap)),ch=desired,cw=Math.max(1,(aw-(cols-1)*gap)/cols);
        int total=(Math.max(0,count)+cols-1)/cols;
        // When more rows exist, make sure the next row visibly peeks in, so scrolling is obvious.
        int peek=ah-rows*(desired+gap);
        if(total>rows&&peek<24){
            // Shrink slightly (cards keep their description line), or show one row fewer at full size plus a larger partial row.
            int shorter=(ah-24)/rows-gap;
            // 78px still fits a title and one description line, so large cards may shrink that far.
            if(shorter>=(desired>=108?78:desired-10))ch=shorter;
            else if(rows>1){ch=Math.max(desired,Math.min(desired+30,(ah-40)/(rows-1)-gap));rows=Math.max(1,(ah+gap)/(ch+gap));}
        }
        int content=total==0?0:total*(ch+gap)-gap,scroll=Math.clamp(requestedScroll,0,Math.max(0,content-ah));
        return new Grid(new Rect(frame.x+margin,top,aw,ah),cols,rows,cw,ch,gap,Math.max(0,count),scroll);
    }
    static Rect toggle(Rect card){return new Rect(card.right()-38,card.bottom()-23,28,14);}
    enum Hit { NONE,CARD,TOGGLE }
    static Hit hit(Rect card,Rect toggle,double x,double y){return !card.contains(x,y)?Hit.NONE:toggle!=null&&toggle.contains(x,y)?Hit.TOGGLE:Hit.CARD;}
    static Hit hit(Rect viewport,Rect card,Rect toggle,double x,double y){return viewport.contains(x,y)?hit(card,toggle,x,y):Hit.NONE;}
}
