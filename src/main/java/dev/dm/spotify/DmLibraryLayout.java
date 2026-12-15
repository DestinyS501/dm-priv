package dev.dm.spotify;

import java.util.*;

/** Screen-space geometry shared by the native library and its input checks. No game state. */
final class DmLibraryLayout {
    record Rect(int x,int y,int w,int h){
        int right(){return x+w;}int bottom(){return y+h;}
        boolean contains(double mx,double my){return mx>=x&&mx<right()&&my>=y&&my<bottom();}
    }
    record Tabs(List<Rect> items,int bottom){}
    static Tabs tabs(int width,int top,int[] textWidths){
        int margin=8,gap=4,x=margin,y=top,row=20;var items=new ArrayList<Rect>();
        for(int tw:textWidths){
            int w=Math.min(Math.max(1,width-2*margin),Math.max(30,tw+26));
            if(x>margin&&x+w>width-margin){x=margin;y+=row+gap;}
            items.add(new Rect(x,y,w,row));x+=w+gap;
        }
        return new Tabs(List.copyOf(items),textWidths.length==0?top:y+row);
    }
    record Grid(Rect area,int columns,int rows,int cardW,int cardH,int gap,int count,int scroll){
        int totalRows(){return (count+columns-1)/columns;}
        int maxScroll(){return Math.max(0,totalRows()-rows);}
        int first(){return scroll*columns;}
        int visible(){return Math.max(0,Math.min(columns*rows,count-first()));}
        Rect cell(int slot){return new Rect(area.x+slot%columns*(cardW+gap),area.y+slot/columns*(cardH+gap),cardW,cardH);}
    }
    static Grid cards(int width,int height,int top,int count,int requestedScroll){
        int margin=width<420?8:14,gap=8,aw=Math.max(1,width-2*margin),ah=Math.max(1,height-20-top);
        int cols=Math.clamp((aw+gap)/(148+gap),1,3),desired=height<300?78:108;
        int rows=Math.max(1,(ah+gap)/(desired+gap)),ch=Math.min(desired,ah),cw=Math.max(1,(aw-(cols-1)*gap)/cols);
        int total=(Math.max(0,count)+cols-1)/cols,scroll=Math.clamp(requestedScroll,0,Math.max(0,total-rows));
        return new Grid(new Rect(margin,top,aw,ah),cols,rows,cw,ch,gap,Math.max(0,count),scroll);
    }
    static Rect toggle(Rect card){return new Rect(card.right()-38,card.bottom()-23,28,14);}
    enum Hit { NONE,CARD,TOGGLE }
    static Hit hit(Rect card,Rect toggle,double x,double y){return !card.contains(x,y)?Hit.NONE:toggle!=null&&toggle.contains(x,y)?Hit.TOGGLE:Hit.CARD;}
}
