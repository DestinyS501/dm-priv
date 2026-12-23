package dev.dm.spotify;

import java.util.*;

/**
 * Screen-space geometry for DM's compact settings window. Pure integer maths with no game state,
 * so every size, clip and hit rule is checked headlessly at small and large GUI scales.
 */
final class DmLibraryLayout {
    private DmLibraryLayout(){}
    record Rect(int x,int y,int w,int h){
        int right(){return x+w;}int bottom(){return y+h;}
        boolean contains(double mx,double my){return mx>=x&&mx<right()&&my>=y&&my<bottom();}
        Rect intersect(Rect other){int left=Math.max(x,other.x),top=Math.max(y,other.y);return new Rect(left,top,Math.max(0,Math.min(right(),other.right())-left),Math.max(0,Math.min(bottom(),other.bottom())-top));}
    }
    static final int MAX_W=500,MAX_H=316,HEADER=26,GUTTER=7;

    /** The centred DM window: comfortably smaller than the screen, never wider than 500 x 316. */
    static Rect window(int screenW,int screenH){
        int sw=Math.max(1,screenW),sh=Math.max(1,screenH);
        int mx=sw<360?2:Math.max(8,sw/14),my=sh<220?2:Math.max(8,sh/14);
        int w=Math.max(1,Math.min(MAX_W,sw-2*mx)),h=Math.max(1,Math.min(MAX_H,sh-2*my));
        return new Rect((sw-w)/2,(sh-h)/2,w,h);
    }
    /** Narrow windows show the category sidebar as an icon rail. */
    static boolean rail(Rect window){return window.w()<380;}

    /** Areas of the home screen inside the window. */
    record Home(Rect header,Rect search,Rect close,Rect sidebar,Rect title,Rect list,Rect footer,boolean rail){}
    static Home home(Rect win){
        boolean rail=rail(win);
        int footerH=win.h()>=200?14:0,top=win.y()+HEADER+1;
        var close=new Rect(win.right()-22,win.y()+4,18,18);
        int sw=Math.min(180,Math.max(60,win.w()*2/5)),sx=close.x()-6-sw;
        var search=new Rect(Math.max(win.x()+44,sx),win.y()+4,Math.max(1,close.x()-6-Math.max(win.x()+44,sx)),18);
        int sideW=rail?26:Math.min(108,Math.max(86,win.w()/5));
        var sidebar=new Rect(win.x(),top,sideW,Math.max(1,win.bottom()-top-footerH));
        int cx=sidebar.right()+8,cw=Math.max(1,win.right()-8-cx);
        int titleH=win.h()<180?12:24;
        var title=new Rect(cx,top+5,cw,titleH);
        int ly=title.bottom()+4;
        var list=new Rect(cx,ly,cw,Math.max(1,win.bottom()-footerH-4-ly));
        var footer=new Rect(win.x()+8,win.bottom()-12,Math.max(1,win.w()-16),footerH==0?0:10);
        return new Home(new Rect(win.x(),win.y(),win.w(),HEADER),search,close,sidebar,title,list,footer,rail);
    }
    /** Category buttons down the sidebar; they shrink on short windows and never overlap. */
    static List<Rect> sidebar(Rect area,int count){
        if(count<=0)return List.of();
        int row=Math.max(1,Math.min(20,(area.h()-4)/count)),gap=row>=16?2:0;var out=new ArrayList<Rect>();
        for(int i=0;i<count;i++)out.add(new Rect(area.x()+3,area.y()+2+i*row,Math.max(1,area.w()-6),Math.max(1,row-gap)));
        return List.copyOf(out);
    }

    /** One-column feature rows with pixel scrolling. Rows after the viewport stay partly visible. */
    record Rows(Rect area,int count,int rowH,int gap,int scroll){
        int contentHeight(){return count==0?0:count*(rowH+gap)-gap;}
        int maxScroll(){return Math.max(0,contentHeight()-area.h);}
        int rowWidth(){return Math.max(1,area.w-(maxScroll()>0?GUTTER:0));}
        Rect row(int index){return new Rect(area.x,area.y+index*(rowH+gap)-scroll,rowWidth(),rowH);}
        boolean visible(int index){var r=row(index).intersect(area);return r.w()>0&&r.h()>0;}
        int first(){return Math.min(count,Math.max(0,scroll/(rowH+gap)));}
        int end(){return Math.min(count,(scroll+area.h+rowH+gap-1)/(rowH+gap));}
    }
    static Rows rows(Rect area,int count,int requestedScroll){
        int rowH=area.h()<100?22:28,gap=3,n=Math.max(0,count);
        int content=n==0?0:n*(rowH+gap)-gap,scroll=Math.clamp(requestedScroll,0,Math.max(0,content-area.h()));
        return new Rows(area,n,rowH,gap,scroll);
    }
    static Rect toggle(Rect row){return new Rect(row.right()-34,row.y()+(row.h()-14)/2,28,14);}
    enum Hit { NONE,ROW,TOGGLE }
    static Hit hit(Rect row,Rect toggle,double x,double y){return !row.contains(x,y)?Hit.NONE:toggle!=null&&toggle.contains(x,y)?Hit.TOGGLE:Hit.ROW;}
    static Hit hit(Rect viewport,Rect row,Rect toggle,double x,double y){return viewport.contains(x,y)?hit(row,toggle,x,y):Hit.NONE;}

    /** A colour sample must leave enough room below it to scroll the actual controls. */
    static int colorPreviewTop(int workHeight){return Math.min(70,Math.max(0,workHeight-48));}
    /** Scale both width and height into the sample panel; never enlarge past the original 2x. */
    static float sampleScale(int textWidth,int availableWidth,int availableHeight){
        return Math.max(0,Math.min(2f,Math.min((float)Math.max(0,availableWidth)/Math.max(1,textWidth),(float)Math.max(0,availableHeight)/9)));
    }

    /** Feature pages: header, then one or two columns, optionally with a fixed footer for Apply/Revert. */
    record Page(Rect header,Rect info,Rect work,Rect side,Rect footer,boolean twoColumn){}
    static Page page(Rect win,int footerH,int infoH){
        int top=win.y()+HEADER+1,pad=8;
        var info=new Rect(win.x()+pad,top+3,Math.max(1,win.w()-2*pad),infoH);
        int y=info.bottom()+(infoH>0?4:2),bottom=win.bottom()-pad;
        boolean two=win.w()>=400&&win.h()>=150;
        if(two){
            int sideW=Math.max(140,Math.min(184,win.w()*9/25));
            int workW=Math.max(1,win.w()-3*pad-sideW),sx=win.x()+2*pad+workW;
            var side=new Rect(sx,y,sideW,Math.max(1,bottom-y-footerH));
            var footer=new Rect(sx,bottom-footerH,sideW,footerH);
            return new Page(new Rect(win.x(),win.y(),win.w(),HEADER),info,new Rect(win.x()+pad,y,workW,Math.max(1,bottom-y)),side,footer,true);
        }
        var work=new Rect(win.x()+pad,y,Math.max(1,win.w()-2*pad),Math.max(1,bottom-y-footerH));
        return new Page(new Rect(win.x(),win.y(),win.w(),HEADER),info,work,new Rect(work.x(),work.bottom(),work.w(),0),new Rect(work.x(),bottom-footerH,work.w(),footerH),false);
    }
}
