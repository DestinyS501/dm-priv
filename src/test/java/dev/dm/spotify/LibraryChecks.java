package dev.dm.spotify;

import java.util.*;

/** Geometry and routing regressions for small GUI scales, scrolling, toggles and placement. */
final class LibraryChecks {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static int run(){
        var form=new DmStudio.Form();form.gap(60);form.gap(60);form.gap(60);
        form.place(null,0,0,150,100);
        check(form.scrollHint().equals("Scroll for more ↓"),"overflowing settings advertise scrolling before interaction");
        int steps=0;while(form.scroll(-1)){form.place(null,0,0,150,100);if(++steps>100)throw new AssertionError("Scroll did not reach bottom");}
        check(steps>0&&form.scrollHint().equals("Scroll back ↑"),"reserved scroll cue leaves the bottom reachable and changes direction");
        check(form.scroll(1),"bottom cue does not prevent scrolling upward");
        form.place(null,0,0,150,100);check(form.scrollHint().equals("Scroll for more ↓"),"moving up restores more-below cue");
        form.place(null,0,0,150,300);check(form.scrollHint().isEmpty()&&!form.scroll(-1),"no cue or scrolling when all settings fit");
        form.place(null,0,0,150,8);check(!form.scrollHint().isEmpty(),"tiny settings regions remain scrollable without inverted bounds");
        var catalog=DmHome.catalog();
        check(Arrays.stream(DmHome.Category.values()).map(c->c.name()).toList().equals(List.of("SLAYER","MINING","FISHING","ECONOMY","COMBAT","CHAT","SPOTIFY","GENERAL")),"The eight reorganised library sections");
        // Parts, cards and commands: every visible part on exactly one card, command-only parts on none, unique commands.
        var parts=DmHome.parts();var partIds=new HashSet<String>();var cmds=new HashSet<String>(Set.of("gui","slayer"));
        for(var p:parts){check(partIds.add(p.id()),"part listed once: "+p.id());check(cmds.add(p.cmd())&&p.cmd().matches("[a-z0-9]+"),"unique /dm command for "+p.id()+": "+p.cmd());check(p.open()!=null,"every part has a menu: "+p.id());}
        var onCards=new HashMap<String,Integer>();
        for(var g:DmHome.groups()){for(String id:g.parts()){check(partIds.contains(id),"card part exists: "+id);onCards.merge(id,1,Integer::sum);check(DmHome.part(id).category()==g.category()||g.parts().size()==1,"combined card parts share its category: "+id);}
            if(g.parts().size()>1)check(cmds.add(g.cmd()),"unique /dm command for card "+g.id());}
        for(var p:parts)check(p.commandOnly()?!onCards.containsKey(p.id()):onCards.getOrDefault(p.id(),0)==1,"part is on exactly one card unless command-only: "+p.id());
        check(DmHome.COMMAND_ONLY.equals(Set.of("trevor","coordinates","reminders","hud-editor"))&&DmHome.part("trevor").cmd().equals("trevortitle")&&DmHome.part("coordinates").cmd().equals("coords"),"requested command-only features and names");
        check(DmHome.part("dark-end").category()==DmHome.Category.SLAYER&&DmHome.part("landmarks").category()==DmHome.Category.MINING&&DmHome.part("craft-flips").category()==DmHome.Category.ECONOMY,"moved features live in their new sections");
        check(DmHome.catalog().size()<35,"library has far fewer cards after merging: "+DmHome.catalog().size());
        var ids=new HashSet<String>();var titles=new HashSet<String>();
        for(var f:catalog){
            check(ids.add(f.id())&&titles.add(f.title()),"Feature appears once in the library: "+f.id());
            check(f.open()!=null&&(f.toggle()==null||f.state()!=null),"Cards open settings and independent toggles have state");
        }
        check(partIds.containsAll(Set.of("inventory","spotify-hud","loadout-title","boss-title","trevor","wisp","katana","slayer-progress","fire-veil","ragnarok","title-font")),"Removing HUD navigation preserves all HUD entry points");
        check(!ids.contains("eman")&&catalog.stream().anyMatch(f->f.id().equals("loadout-title")&&f.category()==DmHome.Category.GENERAL),"Loadout confirmation replaces the retired skip-helper card");
        check(partIds.contains("laser-timer")&&!partIds.contains("eman"),"small laser timer does not restore the removed phase-skip helper");
        check(DmHome.filter(catalog,DmHome.Category.SLAYER,"inventory").stream().anyMatch(f->f.id().equals("inventory")),"Search finds a HUD in its own category from another tab");
        check(DmHome.filter(catalog,DmHome.Category.MINING,"  SPOTIFY ").stream().anyMatch(f->f.id().equals("spotify-hud")),"Case-insensitive global search trims whitespace");
        check(DmHome.filter(catalog,DmHome.Category.MINING,"").stream().allMatch(f->f.category()==DmHome.Category.MINING),"Empty search returns only the selected category");
        check(DmHome.filter(catalog,DmHome.Category.MINING,"not-a-real-feature").isEmpty(),"Unmatched search stays empty");
        int[] labels={36,36,42,42,42,24,30};
        for(int width:new int[]{320,360,420,480,720,960})for(int height:new int[]{180,240,282,450,720}){
            int header=width<420&&height>=230?57:34;
            var tabs=DmLibraryLayout.tabs(width,header+3,labels);
            for(int a=0;a<tabs.items().size();a++){
                var tab=tabs.items().get(a);check(tab.x()>=0&&tab.right()<=width,"Wrapped tabs stay inside the window");
                for(int b=a+1;b<tabs.items().size();b++)check(!overlap(tab,tabs.items().get(b)),"Category hit targets never overlap");
            }
            for(int count:new int[]{0,1,6,13,40}){
                var last=DmLibraryLayout.cards(width,height,tabs.bottom()+40,count,Integer.MAX_VALUE);
                check(last.scroll()==last.maxScroll(),"Scrolling clamps to the final populated page");
                check(last.first()+last.visible()==count,"Final page keeps the last feature reachable");
                var seen=new HashSet<Integer>();
                var offsets=new TreeSet<Integer>();offsets.add(0);offsets.add(last.maxScroll());
                for(int pixel=0;pixel<=last.maxScroll();pixel+=Math.max(1,(last.cardH()+last.gap())/3))offsets.add(pixel);
                for(int scroll:offsets){
                    var grid=DmLibraryLayout.cards(width,height,tabs.bottom()+40,count,scroll);
                    for(int slot=0;slot<grid.visible();slot++){
                        var card=grid.cell(slot);seen.add(grid.first()+slot);var toggle=DmLibraryLayout.toggle(card);
                        var clipped=card.intersect(grid.area());
                        check(clipped.w()>0&&clipped.h()>0&&clipped.y()>=grid.area().y()&&clipped.bottom()<=height-20&&card.x()>=0&&card.right()<=width,"Partial cards are clipped to the content viewport");
                        check(toggle.x()>=card.x()&&toggle.y()>=card.y()&&toggle.right()<=card.right()&&toggle.bottom()<=card.bottom(),"Toggle stays wholly inside its card");
                        check(DmLibraryLayout.hit(grid.area(),card,toggle,toggle.x()+1,toggle.y()+1)==(grid.area().contains(toggle.x()+1,toggle.y()+1)?DmLibraryLayout.Hit.TOGGLE:DmLibraryLayout.Hit.NONE),"Clipped toggle cannot open a card or receive a hidden click");
                        check(DmLibraryLayout.hit(grid.area(),card,toggle,clipped.x()+.5,clipped.y()+.5)==DmLibraryLayout.Hit.CARD,"Visible part of a card opens its settings");
                        check(DmLibraryLayout.hit(grid.area(),card,toggle,card.right(),card.y())==DmLibraryLayout.Hit.NONE,"Card edge cannot steal a neighbour's click");
                    }
                }
                check(seen.size()==count,"Every feature is reachable through scrolling");
            }
        }
        // Centred window: every common game window size at GUI scales 1-6 (scaled sizes are floor(raw/scale)).
        int[][] raw={{854,480},{1024,600},{1280,720},{1366,768},{1600,900},{1920,1080},{2560,1440},{3024,1964},{3840,2160},{800,600}};
        for(int[] r:raw)for(int scale=1;scale<=6;scale++){
            int sw=r[0]/scale,sh=r[1]/scale;if(sw<240||sh<160)continue;
            var win=DmLibraryLayout.window(sw,sh);
            check(win.x()>=0&&win.y()>=0&&win.right()<=sw&&win.bottom()<=sh,"DM window stays on screen at "+sw+"x"+sh);
            check(win.w()<=760&&win.h()<=460,"DM window is capped on large displays at "+sw+"x"+sh);
            check(Math.abs(win.x()-(sw-win.right()))<=1&&Math.abs(win.y()-(sh-win.bottom()))<=1,"DM window is centred at "+sw+"x"+sh);
            check(win.x()>=4&&win.y()>=4,"Some of the game stays visible around the window at "+sw+"x"+sh);
            if(sw>=640&&sh>=400)check(win.w()<=sw*0.8+1&&win.h()<=sh*0.82+1&&win.w()>=Math.min(512,sw*0.7),"Roomy screens get a compact ~78% x 80% window at "+sw+"x"+sh);
            // Library: header, tabs and cards inside the window.
            boolean narrow=win.w()<420&&win.h()>=230;int header=win.y()+(narrow?57:34);
            var tabs=DmLibraryLayout.tabs(win.x(),win.w(),header+3,labels);
            for(int a=0;a<tabs.items().size();a++){
                var tab=tabs.items().get(a);check(tab.x()>=win.x()&&tab.right()<=win.right(),"Tabs stay inside the window at "+sw+"x"+sh);
                for(int b=a+1;b<tabs.items().size();b++)check(!overlap(tab,tabs.items().get(b)),"Tabs never overlap in the window");
            }
            int contentTop=tabs.bottom()+5+35;
            for(int count:new int[]{1,7,13,40}){
                var grid=DmLibraryLayout.cards(win,contentTop,count,0);
                check(grid.area().x()>=win.x()&&grid.area().right()<=win.right()-8&&grid.area().bottom()<=win.bottom()-20,"Card viewport leaves room for the scroll bar and footer at "+sw+"x"+sh);
                for(int slot=0;slot<grid.visible();slot++){var c=grid.cell(slot);check(c.x()>=win.x()&&c.right()<=win.right(),"Cards stay inside the window horizontally");}
                if(grid.maxScroll()>0&&grid.area().h()>=grid.cardH()+40){
                    int fullRows=(grid.area().h()+grid.gap())/(grid.cardH()+grid.gap());
                    var peek=grid.card(fullRows*grid.columns()).intersect(grid.area());
                    check(peek.h()>=8,"A partly visible row shows that the library scrolls at "+sw+"x"+sh+" ("+count+" cards)");
                }
                var end=DmLibraryLayout.cards(win,contentTop,count,Integer.MAX_VALUE);
                check(end.first()+end.visible()==count,"Last card reachable inside the window at "+sw+"x"+sh);
            }
            // Settings page: workspace and inspector inside the window and never overlapping.
            var stabs=DmLibraryLayout.tabs(win.x(),win.w(),win.y()+DmStudio.HEADER_H+3,labels);int top=stabs.bottom()+6;
            boolean compact=win.w()<560||win.h()<250;
            int iw=compact?Math.min(165,Math.max(130,win.w()*2/5)):Math.max(150,Math.min(190,win.w()/4));
            for(boolean open:new boolean[]{true,false}){
                var st=DmLibraryLayout.studio(win,top,30,iw,open,!compact,true);
                var w=st.work();
                check(w.x()>=win.x()&&w.right()<=win.right()&&w.bottom()<=win.bottom(),"Settings workspace stays inside the window at "+sw+"x"+sh);
                if(open){var i=st.inspector();
                    check(i.x()>=win.x()&&i.right()<=win.right()&&i.bottom()<=win.bottom()&&i.y()>=top,"Settings sidebar stays inside the window at "+sw+"x"+sh);
                    check(w.right()<=i.x(),"Workspace and sidebar never overlap at "+sw+"x"+sh);}
            }
            var full=DmLibraryLayout.studio(new DmLibraryLayout.Rect(0,0,sw,sh),top,30,iw,true,true,false);
            check(full.inspector().right()==sw-8,"HUD editors keep the whole game area");
        }
        var partial=DmLibraryLayout.cards(720,360,80,20,0);
        check(partial.visible()==9&&partial.card(6).intersect(partial.area()).h()>0&&partial.card(6).intersect(partial.area()).h()<partial.cardH(),"Two full rows also show the start of the next row");
        var moved=DmLibraryLayout.cards(720,360,80,20,13);
        check(moved.card(0).y()==partial.card(0).y()-13&&moved.card(3).y()==partial.card(3).y()-13,"Pixel scrolling moves every row continuously");
        check(DmLibraryLayout.hit(moved.area(),moved.card(0),DmLibraryLayout.toggle(moved.card(0)),moved.card(0).x()+2,79)==DmLibraryLayout.Hit.NONE,"Card portion behind header is not clickable");
        check(DmLibraryLayout.hit(moved.area(),moved.card(6),DmLibraryLayout.toggle(moved.card(6)),moved.card(6).x()+2,341)==DmLibraryLayout.Hit.NONE,"Card portion behind footer is not clickable");
        var motion=new DmScrollMotion();motion.limit(1000);motion.advance(1);motion.wheel(-.125);motion.advance(16_000_001);
        check(motion.target()==4&&motion.position()>0&&motion.position()<4,"Fractional trackpad input is retained and eased");
        for(int frame=2;frame<=90;frame++)motion.advance(frame*16_000_000L+1);
        check(motion.position()==4,"Scroll settles precisely without continuing to rebuild content");
        motion.wheel(-1000);check(motion.target()==1000,"Large wheel input cannot overscroll the bottom");
        motion.jump(800);motion.wheel(1000);double previous=motion.position();motion.advance(2_000_000_000L);motion.advance(2_016_000_000L);
        check(motion.target()==0&&motion.position()<previous&&motion.position()>=0,"Direction reverses without overscroll");
        motion.limit(2);check(motion.position()<=2&&motion.target()<=2,"Resize clamps both position and animation target");
        check(DmScrollMotion.reveal(0,300,100,250)==150&&DmScrollMotion.reveal(200,100,100,250)==100,"Keyboard focus reveals cards in either direction");
        check(DmScrollMotion.reveal(0,0,108,30)==0&&DmScrollMotion.reveal(0,90,14,30)==74,"Tiny viewport can focus a card header or its lower toggle");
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
        // No cursor reset: only a menu that replaces another within the window keeps the cursor.
        check(CursorKeep.restore(true,40,150,true,true),"menu swap within the window keeps the cursor");
        check(!CursorKeep.restore(true,400,150,true,true),"a menu opened later is centred as usual");
        check(!CursorKeep.restore(false,40,150,true,true),"switched off leaves vanilla behaviour");
        check(!CursorKeep.restore(true,40,150,false,true)&&CursorKeep.restore(true,40,150,false,false),"container-only option");
        check(CursorKeep.restore(true,0,0,true,true)&&!CursorKeep.restore(true,-1,150,true,true),"zero window still covers same-frame swaps; no stale time");
        check(DmHome.part("cursor").cmd().equals("nocursorreset")&&DmHome.part("cursor").category()==DmHome.Category.GENERAL,"No cursor reset card and command");
        return checks;
    }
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
