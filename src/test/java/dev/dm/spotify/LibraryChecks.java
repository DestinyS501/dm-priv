package dev.dm.spotify;

import java.util.*;

/** Geometry and routing regressions for small GUI scales, scrolling, toggles and placement. */
final class LibraryChecks {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static int run(){
        var catalog=DmHome.catalog();
        check(Arrays.stream(DmHome.Category.values()).map(c->c.name()).toList().equals(List.of("SLAYER","MINING","HOLLOWS","FISHING","SPOTIFY","CHAT","TOOLS")),"Only the seven requested library sections remain");
        var ids=new HashSet<String>();var titles=new HashSet<String>();
        for(var f:catalog){
            check(ids.add(f.id())&&titles.add(f.title()),"Feature appears once in the library: "+f.id());
            check(f.open()!=null&&(f.toggle()==null||f.state()!=null),"Cards open settings and independent toggles have state");
        }
        check(ids.containsAll(Set.of("inventory","spotify-hud","eman","boss-title","trevor","wisp","katana","slayer-progress","fire-veil","ragnarok","title-font")),"Removing HUD navigation preserves all HUD entry points");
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
                for(int scroll=0;scroll<=last.maxScroll();scroll++){
                    var grid=DmLibraryLayout.cards(width,height,tabs.bottom()+40,count,scroll);
                    for(int slot=0;slot<grid.visible();slot++){
                        var card=grid.cell(slot);seen.add(grid.first()+slot);var toggle=DmLibraryLayout.toggle(card);
                        check(card.x()>=0&&card.y()>=0&&card.right()<=width&&card.bottom()<=height-19,"Visible card fits without partial offscreen controls");
                        check(toggle.x()>=card.x()&&toggle.y()>=card.y()&&toggle.right()<=card.right()&&toggle.bottom()<=card.bottom(),"Toggle stays wholly inside its card");
                        check(DmLibraryLayout.hit(card,toggle,toggle.x()+1,toggle.y()+1)==DmLibraryLayout.Hit.TOGGLE,"Toggle click cannot open the card");
                        check(DmLibraryLayout.hit(card,toggle,card.x()+2,card.y()+2)==DmLibraryLayout.Hit.CARD,"Whole card opens its settings");
                        check(DmLibraryLayout.hit(card,toggle,card.right(),card.y())==DmLibraryLayout.Hit.NONE,"Card edge cannot steal a neighbour's click");
                    }
                }
                check(seen.size()==count,"Every feature is reachable through scrolling");
            }
        }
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
