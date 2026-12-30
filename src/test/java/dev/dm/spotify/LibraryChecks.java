package dev.dm.spotify;

import java.util.*;

/** Geometry and routing regressions for small GUI scales, scrolling, toggles and placement. */
final class LibraryChecks {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static int run(){
        var form=new DmStudio.Form();form.gap(60);form.gap(60);form.gap(60);
        form.place(null,0,0,150,100);
        check(form.contentHeight()==184&&form.overflowing()&&form.maxScroll()==84,"overflowing settings report their exact scroll range");
        check(form.scroll(-.25)&&form.target()==8,"fractional trackpad input scrolls a proportional distance");
        int steps=0;while(form.scroll(-1)){if(++steps>100)throw new AssertionError("Scroll did not reach bottom");}
        check(form.target()==form.maxScroll()&&!form.scroll(-1),"the bottom is reachable and cannot overscroll");
        check(form.scroll(1),"the bottom can scroll back up");
        form.place(null,0,0,150,300);check(!form.overflowing()&&!form.scroll(-1),"no scrolling when all settings fit");
        form.place(null,0,0,150,8);check(form.overflowing()&&form.maxScroll()==176,"tiny settings regions remain scrollable without inverted bounds");
        form.place(null,0,0,150,100);form.jump(50);form.place(null,0,0,150,100);
        check(form.position()==50,"rebuilding a page keeps its scroll position");
        form.place(null,0,0,150,170);check(form.position()==14&&form.target()==14,"a taller window clamps position and target together");
        form.place(null,10,20,150,100);
        check(form.barContains(157,60)&&!form.barContains(110,60)&&!form.barContains(157,121),"only the visible gutter grabs the scrollbar");
        form.dragBar(400,0);check(form.position()==form.maxScroll(),"dragging the scrollbar past the end clamps");
        form.dragBar(-400,0);check(form.position()==0,"dragging above the start clamps");
        check(form.viewport().contains(12,25)&&!form.viewport().contains(12,121)&&!form.viewport().contains(12,19),"controls outside the visible region are not hit-testable");
        var merged=new DmStudio.Form();merged.gap(10);var side=new DmStudio.Form();side.gap(20);
        merged.append("Details",side);check(merged.contentHeight()==62,"narrow windows append details under one header");
        var plain=new DmStudio.Form();plain.append("Details",new DmStudio.Form());check(plain.isEmpty(),"empty details add no header");
        double[] linked={.2};
        var slider=new DmUi.Slider(0,0,100,0,1,.01,()->linked[0],v->linked[0]=v,Double::toString,"Linked bound");
        linked[0]=.9;
        check(slider.valueText().equals("0.9")&&Math.abs(slider.current()-.9)<1e-9,"Cached sliders reflect linked range/exact-size changes without rebuilding or saving");
        linked[0]=.35;
        check(slider.valueText().equals("0.35")&&Math.abs(slider.current()-.35)<1e-9,"Cached slider can follow a second external value change");
        var catalog=DmHome.catalog();
        check(Arrays.stream(DmHome.Category.values()).map(c->c.name()).toList().equals(List.of("SLAYER","MINING","HOLLOWS","FISHING","SPOTIFY","CHAT","TOOLS")),"Only the seven requested library sections remain");
        var ids=new HashSet<String>();var titles=new HashSet<String>();
        for(var f:catalog){
            check(ids.add(f.id())&&titles.add(f.title()),"Feature appears once in the library: "+f.id());
            check(f.open()!=null&&(f.toggle()==null||f.state()!=null),"Cards open settings and independent toggles have state");
        }
        check(catalog.stream().anyMatch(f->f.id().equals("word-replacements")&&f.category()==DmHome.Category.CHAT),"Word editor has one Chat entry");
        check(catalog.stream().filter(f->f.id().equals("mob-nametags")&&f.category()==DmHome.Category.TOOLS).count()==1,"Mob nametag filter has one Tools entry");
        check(ids.containsAll(Set.of("inventory","spotify-hud","loadout-title","boss-title","trevor","wisp","katana","slayer-progress","fire-veil","ragnarok","title-font")),"Removing HUD navigation preserves all HUD entry points");
        check(!ids.contains("eman")&&catalog.stream().anyMatch(f->f.id().equals("loadout-title")&&f.category()==DmHome.Category.TOOLS),"Loadout confirmation replaces the retired skip-helper card");
        var rngGoal=catalog.stream().filter(f->f.id().equals("rng-goal")).toList();
        check(rngGoal.size()==1&&rngGoal.getFirst().title().equals("RNG goal")&&rngGoal.getFirst().state()!=null&&rngGoal.getFirst().toggle()!=null,"RNG goal is the single toggleable cutoff-reminder entry");
        check(!ids.contains("rng-alert")&&rngGoal.getFirst().description().toLowerCase(Locale.ROOT).contains("turn off"),"The cutoff reminder is discoverable from RNG goal without a competing generic alert entry");
        check(ids.contains("laser-timer")&&!ids.contains("eman"),"small laser timer does not restore the removed phase-skip helper");
        check(DmHome.filter(catalog,DmHome.Category.SLAYER,"inventory").stream().anyMatch(f->f.id().equals("inventory")),"Search finds a HUD in its own category from another tab");
        check(DmHome.filter(catalog,DmHome.Category.MINING,"  SPOTIFY ").stream().anyMatch(f->f.id().equals("spotify-hud")),"Case-insensitive global search trims whitespace");
        check(DmHome.filter(catalog,DmHome.Category.MINING,"").stream().allMatch(f->f.category()==DmHome.Category.MINING),"Empty search returns only the selected category");
        check(DmHome.filter(catalog,DmHome.Category.MINING,"not-a-real-feature").isEmpty(),"Unmatched search stays empty");
        for(int sw:new int[]{240,320,360,427,480,640,854,960,1280,1920})for(int sh:new int[]{160,180,220,240,282,360,450,540,720,1080}){
            var win=DmLibraryLayout.window(sw,sh);var screen=new DmLibraryLayout.Rect(0,0,sw,sh);
            check(inside(win,screen)&&win.w()<=DmLibraryLayout.MAX_W&&win.h()<=DmLibraryLayout.MAX_H,"Window stays on screen within its maximum size");
            check(Math.abs(win.x()-(sw-win.right()))<=1&&Math.abs(win.y()-(sh-win.bottom()))<=1,"Window is centred");
            if(sw>=360&&sh>=220)check(win.w()<=sw-16&&win.h()<=sh-16,"Window is comfortably smaller than the screen");
            var home=DmLibraryLayout.home(win);
            for(var r:List.of(home.header(),home.search(),home.close(),home.sidebar(),home.title(),home.list()))check(inside(r,win)&&r.w()>0&&r.h()>0,"Home areas stay inside the window");
            check(!overlap(home.search(),home.close())&&!overlap(home.sidebar(),home.list())&&!overlap(home.title(),home.list()),"Search, close, sidebar and list never overlap");
            check(home.rail()==(win.w()<380),"Narrow windows use the icon rail");
            var tabs=DmLibraryLayout.sidebar(home.sidebar(),DmHome.Category.values().length);
            check(tabs.size()==7,"Every category has a sidebar button");
            for(int a=0;a<tabs.size();a++){
                check(inside(tabs.get(a),home.sidebar()),"Category buttons stay in the sidebar");
                for(int b=a+1;b<tabs.size();b++)check(!overlap(tabs.get(a),tabs.get(b)),"Category hit targets never overlap");
            }
            for(int footer:new int[]{0,38}){
                var page=DmLibraryLayout.page(win,footer,10);
                check(inside(page.work(),win)&&inside(page.footer(),win)&&inside(page.info(),win),"Feature page areas stay inside the window");
                check(page.twoColumn()==(win.w()>=400&&win.h()>=150),"Details dock beside settings only when there is room");
                if(page.twoColumn())check(!overlap(page.work(),page.side())&&!overlap(page.side(),page.footer())&&inside(page.side(),win),"Settings and details columns are separate");
                else check(!overlap(page.work(),page.footer()),"Single-column footer never covers settings");
            }
            var area=home.list();
            for(int count:new int[]{0,1,6,14,40}){
                var last=DmLibraryLayout.rows(area,count,Integer.MAX_VALUE);
                check(last.scroll()==last.maxScroll()&&(count==0||last.row(count-1).bottom()<=area.bottom()),"Scrolling clamps so the last feature is fully reachable");
                var seen=new HashSet<Integer>();var offsets=new TreeSet<Integer>(List.of(0,last.maxScroll()));
                for(int pixel=0;pixel<=last.maxScroll();pixel+=Math.max(1,last.rowH()/3))offsets.add(pixel);
                for(int scroll:offsets){
                    var rows=DmLibraryLayout.rows(area,count,scroll);
                    for(int i=0;i<count;i++){
                        if(!rows.visible(i))continue;seen.add(i);
                        var row=rows.row(i);var toggle=DmLibraryLayout.toggle(row);var clipped=row.intersect(area);
                        check(clipped.h()>0&&row.x()>=area.x()&&row.right()<=area.right(),"Rows are clipped to the list viewport");
                        check(inside(toggle,row),"Toggle stays wholly inside its row");
                        check(DmLibraryLayout.hit(area,row,toggle,toggle.x()+1,toggle.y()+1)==(area.contains(toggle.x()+1,toggle.y()+1)?DmLibraryLayout.Hit.TOGGLE:DmLibraryLayout.Hit.NONE),"A toggle never opens its row and a clipped toggle takes no click");
                        check(DmLibraryLayout.hit(area,row,toggle,clipped.x()+.5,clipped.y()+.5)==DmLibraryLayout.Hit.ROW,"Any visible part of a row opens its settings");
                        check(DmLibraryLayout.hit(area,row,toggle,row.right(),row.y())==DmLibraryLayout.Hit.NONE,"Row edges cannot steal a neighbour's click");
                    }
                }
                check(seen.size()==count,"Every feature row is reachable through scrolling");
            }
        }
        for(int workHeight:new int[]{0,20,48,60,75,120,240}){
            int reserved=DmLibraryLayout.colorPreviewTop(workHeight);
            check(reserved>=0&&reserved<=workHeight&&workHeight-reserved>=Math.min(48,workHeight),"Colour preview leaves controls reachable even on short pages");
        }
        for(int available:new int[]{0,20,80,160,300})for(int textWidth:new int[]{1,80,200,700}){
            float scale=DmLibraryLayout.sampleScale(textWidth,available,22);
            check(Float.isFinite(scale)&&scale>=0&&scale<=2&&textWidth*scale<=available+.001&&9*scale<=22.001,"Colour sample fits its width and height without entering adjacent settings");
        }
        var partial=DmLibraryLayout.rows(new DmLibraryLayout.Rect(0,0,300,200),20,0);
        check(partial.row(6).intersect(partial.area()).h()>0&&partial.row(6).intersect(partial.area()).h()<partial.rowH(),"The next row is partly visible so scrolling is obvious");
        check(partial.rowWidth()==300-DmLibraryLayout.GUTTER&&DmLibraryLayout.rows(new DmLibraryLayout.Rect(0,0,300,200),2,0).rowWidth()==300,"Rows leave a gutter for the visible scrollbar only when needed");
        var moved=DmLibraryLayout.rows(new DmLibraryLayout.Rect(0,0,300,200),20,13);
        check(moved.row(0).y()==partial.row(0).y()-13&&moved.row(5).y()==partial.row(5).y()-13,"Pixel scrolling moves every row continuously");
        check(DmLibraryLayout.hit(moved.area(),moved.row(0),null,2,-1)==DmLibraryLayout.Hit.NONE,"Row portion above the list is not clickable");
        check(DmLibraryLayout.rows(new DmLibraryLayout.Rect(0,0,300,90),5,0).rowH()==22,"Short windows use compact rows");
        check(HudPlacement.resize(1,.25,.01,.5,3)==1.0025&&HudPlacement.resize(1,-.5,.01,.5,3)==.995,"Trackpad resizing is continuous");
        check(HudPlacement.resize(2.99,5,.01,.5,3)==3&&HudPlacement.resize(.51,-5,.01,.5,3)==.5&&HudPlacement.resize(1.2,Double.NaN,.01,.5,3)==1.2,"Wheel resizing stays within bounds and ignores invalid input");
        var motion=new DmScrollMotion();motion.limit(1000);motion.advance(1);motion.wheel(-.125);motion.advance(16_000_001);
        check(motion.target()==4&&motion.position()>0&&motion.position()<4,"Fractional trackpad input is retained and eased");
        for(int frame=2;frame<=90;frame++)motion.advance(frame*16_000_000L+1);
        check(motion.position()==4,"Scroll settles precisely without continuing to rebuild content");
        motion.wheel(-1000);check(motion.target()==1000,"Large wheel input cannot overscroll the bottom");
        motion.jump(800);motion.wheel(1000);double previous=motion.position();motion.advance(2_000_000_000L);motion.advance(2_016_000_000L);
        check(motion.target()==0&&motion.position()<previous&&motion.position()>=0,"Direction reverses without overscroll");
        motion.limit(2);check(motion.position()<=2&&motion.target()<=2,"Resize clamps both position and animation target");
        check(DmScrollMotion.reveal(0,300,100,250)==150&&DmScrollMotion.reveal(200,100,100,250)==100,"Keyboard focus reveals rows and controls in either direction");
        check(DmScrollMotion.reveal(0,0,108,30)==0&&DmScrollMotion.reveal(0,90,14,30)==74,"Tiny viewport can focus a row or its toggle");
        for(var icon:DmIcons.values()){
            String path="/assets/spotify_dm/textures/gui/library/"+icon.name().toLowerCase(Locale.ROOT)+".png";
            try(var input=new java.io.DataInputStream(Objects.requireNonNull(LibraryChecks.class.getResourceAsStream(path)))){
                check(input.readLong()==0x89504e470d0a1a0aL,"Bundled icon is a PNG");input.skipNBytes(8);
                check(input.readInt()==24&&input.readInt()==24,"Icons are small cached 24px textures");
            }catch(Exception e){throw new AssertionError("Missing or invalid icon: "+path,e);}
        }
        var model=new FakeModel(true,false);HudPlacement.snapX(model,600,400);
        check(model.centerX()&&model.x==250,"Center-capable HUD retains a horizontal lock");
        HudPlacement.snapY(model,600,400);
        check(model.centerX()&&model.y==180,"Vertical snap preserves an existing horizontal lock");
        HudPlacement.drag(model,251,210,600,400);
        check(model.centerX()&&model.x==250&&model.y==210,"Vertical dragging retains a nearby centre lock");
        HudPlacement.drag(model,270,220,600,400);
        check(!model.centerX()&&model.x==270,"Dragging away releases horizontal centering");
        var both=new FakeModel(true,true);HudPlacement.snapY(both,600,400);HudPlacement.snapX(both,600,400);
        HudPlacement.drag(both,251,181,600,400);
        check(both.centerX()&&both.centerY(),"Dragging near both guides retains both locks");
        HudPlacement.drag(both,251,205,600,400);
        check(both.centerX()&&!both.centerY(),"Dragging vertically away releases only the vertical lock");
        var fixed=new FakeModel(false,false);HudPlacement.snapX(fixed,600,400);HudPlacement.snapY(fixed,600,400);
        check(fixed.x==250&&fixed.y==180,"HUDs without persistent centre settings still support both snap buttons");
        check(HudPlacement.toolbarY(new int[]{100,0,150,30},400)==375,"Placement controls leave a top-centred HUD accessible");
        check(HudPlacement.toolbarY(new int[]{100,360,150,30},400)==6,"Placement controls leave a bottom HUD accessible");
        var stage=new DmStage();stage.layout(0,0,0,-4,320,180);
        check(Float.isFinite(stage.k)&&stage.k>0&&stage.w>0&&stage.h>0,"Tiny editor workspaces cannot invert the preview transform");
        return checks;
    }
    private static boolean inside(DmLibraryLayout.Rect a,DmLibraryLayout.Rect b){return a.x()>=b.x()&&a.y()>=b.y()&&a.right()<=b.right()&&a.bottom()<=b.bottom();}
    private static boolean overlap(DmLibraryLayout.Rect a,DmLibraryLayout.Rect b){return a.x()<b.right()&&a.right()>b.x()&&a.y()<b.bottom()&&a.bottom()>b.y();}
    private static final class FakeModel implements HudStudio.Model {
        final boolean canX,canY;boolean cx,cy;int x=20,y=30;
        FakeModel(boolean canX,boolean canY){this.canX=canX;this.canY=canY;}
        public String title(){return "Test HUD";}
        public int[] bounds(int w,int h){return new int[]{x,y,100,40};}
        public void moveTo(double l,double t,int w,int h){x=(int)l;y=(int)t;cx=cy=false;}
        public double scale(){return 1;}public void scale(double value){}
        public boolean canCenterX(){return canX;}public boolean centerX(){return cx;}
        public void centerX(boolean on,int w,int h){cx=on;if(on)x=(w-100)/2;}
        public boolean canCenterY(){return canY;}public boolean centerY(){return cy;}
        public void centerY(boolean on,int w,int h){cy=on;if(on)y=(h-40)/2;}
        public void reset(){}public void draw(net.minecraft.client.gui.GuiGraphicsExtractor g){}public void save(){}
    }
}
