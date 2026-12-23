package dev.dm.spotify;

/** One hovered item's scroll/zoom. No world, UI, file or network access. */
final class TooltipScrollState {
    private static final long FRESH=1_000_000_000L;
    private static final double BORDER=4,EDGE=2;
    private double baseScale=1,zoom,offset,limit,fitLimit=TooltipScroll.MAX_SCALE;
    private int headerExtent=18,lastLineHeight=10;
    private long lastDrawn;
    private boolean drawn;
    record Placement(double x,double y,double scale,double limit,double top) {}

    void baseScale(double value){baseScale=Double.isFinite(value)?Math.clamp(value,.5,2):1;}
    double requestedScale(){return Math.clamp(baseScale+zoom,TooltipScroll.MIN_SCALE,TooltipScroll.MAX_SCALE);}
    double offset(){return offset;}
    double limit(){return limit;}
    void contentBounds(int header,int lastLine){headerExtent=Math.max(0,header);lastLineHeight=Math.max(1,lastLine);}
    double scaleForWidth(int width,int screenW){
        // Include the backing/frame, not just the text. Width has no unreachable off-screen end.
        return Math.min(requestedScale(),Math.max(1,screenW-2*EDGE)/(Math.max(0,width)+2*BORDER));
    }
    Placement place(int width,int height,int screenW,int screenH,int preferredX,int preferredY,long now){
        fitLimit=Math.min(TooltipScroll.MAX_SCALE,Math.max(1,screenW-2*EDGE)/(Math.max(0,width)+2*BORDER));
        double scale=scaleForWidth(width,screenW),margin=EDGE+BORDER*scale;
        double visible=Math.max(0,screenH-2*margin),tall=Math.max(0,height)*scale;
        double overflow=Math.max(0,tall-visible);
        double naturalTop=overflow>0?margin:Math.clamp(preferredY,margin,Math.max(margin,screenH-margin-tall));
        // Wheel scrolling is available even if every line fits. First move toward the top;
        // then scroll the body beneath the pinned name. Stop with the final line still visible.
        double finalRoom=Math.min(tall,(headerExtent+lastLineHeight+4)*scale);
        limit=Math.max(overflow,naturalTop-margin+Math.max(0,tall-finalRoom));
        offset=Math.clamp(offset,0,limit);
        double x=Math.clamp(preferredX,margin,Math.max(margin,screenW-margin-Math.max(0,width)*scale));
        double y=naturalTop-offset,headerTop=Math.max(margin,y);
        lastDrawn=now;drawn=true;
        return new Placement(x,y,scale,limit,headerTop);
    }
    boolean wheel(double horizontal,double vertical,boolean ctrl,int scrollSpeed,int scaleSpeed,long now){
        if(!drawn||now-lastDrawn<0||now-lastDrawn>FRESH)return false;
        // macOS can report Shift+wheel as horizontal movement. Both still scroll vertically.
        double amount=vertical!=0?vertical:horizontal;
        if(!Double.isFinite(amount)||amount==0)return false;
        if(ctrl){
            double cap=Math.max(TooltipScroll.MIN_SCALE,fitLimit);
            double requested=Math.clamp(Math.min(requestedScale(),cap)+amount*scaleSpeed*.05,TooltipScroll.MIN_SCALE,cap);
            zoom=requested-baseScale;
            return true;
        }
        if(limit<=0)return false;
        offset=Math.clamp(offset-amount*scrollSpeed*4,0,limit);
        // Keep owning the wheel at both ends; don't accidentally scroll the inventory underneath.
        return true;
    }
    void reset(){zoom=offset=limit=0;fitLimit=TooltipScroll.MAX_SCALE;lastDrawn=0;drawn=false;}
}
