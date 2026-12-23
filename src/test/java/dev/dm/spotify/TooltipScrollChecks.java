package dev.dm.spotify;

import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** Renderer placement, hover lifetime and real wheel sequences; no Minecraft window required. */
final class TooltipScrollChecks {
    private static int checks;
    private static final long NOW=2_000_000_000L;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError("Tooltip scrolling: "+message);}
    private static boolean near(double a,double b){return Math.abs(a-b)<.0001;}
    static int run(){
        checks=0;
        var s=new TooltipScrollState();
        check(!s.wheel(0,-1,false,3,3,NOW),"no tooltip does not steal the wheel");
        var first=s.place(100,500,400,300,380,-203,NOW);
        check(first.x()>=0&&first.x()+100*first.scale()<400&&first.y()>0,"tall tooltip starts at its top, even if vanilla puts it above the screen");
        check(s.wheel(0,1,false,3,3,NOW)&&near(s.offset(),0),"top owns the wheel without moving the menu");
        check(s.wheel(0,-1,false,3,3,NOW)&&near(s.offset(),12),"wheel down reveals lower content");
        check(s.wheel(-1,0,false,3,3,NOW)&&near(s.offset(),24),"Mac Shift/horizontal wheel is vertical");
        s.place(140,700,400,300,80,-400,NOW);
        check(near(s.offset(),24),"Shift expansion or changing price text preserves the position");
        check(s.wheel(0,1,true,3,3,NOW)&&near(s.requestedScale(),1.15),"control wheel zooms");
        s.place(180,720,400,300,80,-400,NOW);
        check(near(s.requestedScale(),1.15)&&near(s.offset(),24),"a changing tooltip retains its zoom too");
        s.wheel(0,-10000,false,3,3,NOW);
        var bottom=s.place(180,720,400,300,80,-400,NOW);
        check(near(s.offset(),s.limit())&&bottom.y()+720*bottom.scale()<300,"last line can be reached with a visible bottom border");
        check(s.wheel(0,-1,false,3,3,NOW),"bottom owns the wheel without leaking into the menu");
        check(!s.wheel(0,Double.NaN,false,3,3,NOW)&&!s.wheel(0,Double.POSITIVE_INFINITY,true,3,3,NOW),"invalid wheel deltas ignored");
        check(!s.wheel(0,-1,false,3,3,NOW+1_000_000_001L),"a stale tooltip cannot take input");
        var paused=s.place(180,720,400,300,80,-400,NOW+2_000_000_000L);
        check(near(paused.limit(),s.offset())&&near(s.requestedScale(),1.15),"a slow frame does not reset the tooltip");
        s.place(100,40,400,300,80,40,NOW);
        check(s.limit()>0&&s.offset()<=s.limit()&&s.wheel(0,-1,false,3,3,NOW),"fitting tooltips also own their wheel and keep a bounded position");
        for(int i=0;i<100;i++)s.wheel(0,1,true,3,3,NOW);
        check(near(s.requestedScale(),TooltipScroll.MAX_SCALE),"zoom capped at maximum");
        for(int i=0;i<100;i++)s.wheel(0,-1,true,3,3,NOW);
        check(near(s.requestedScale(),TooltipScroll.MIN_SCALE),"zoom capped at minimum");

        var fine=new TooltipScrollState();var coarse=new TooltipScrollState();
        fine.place(100,500,400,300,4,4,NOW);coarse.place(100,500,400,300,4,4,NOW);
        for(int i=0;i<100;i++)fine.wheel(0,-.01,false,3,3,NOW);
        coarse.wheel(0,-1,false,3,3,NOW);
        check(near(fine.offset(),coarse.offset()),"100 tiny trackpad deltas equal one wheel notch");
        for(int i=0;i<100;i++)fine.wheel(0,.01,true,3,3,NOW);
        coarse.wheel(0,1,true,3,3,NOW);
        check(near(fine.requestedScale(),coarse.requestedScale()),"fractional zoom does not jump full steps");

        // Identity uses the actual hovered screen/slot/item, not tooltip dimensions.
        TooltipScroll.reset();Object screen=new Object(),slot=new Object();
        var session=TooltipScroll.remember(screen,slot,ItemStack.EMPTY);
        session.place(100,500,400,300,4,4,NOW);session.wheel(0,-1,false,3,3,NOW);session.wheel(0,1,true,3,3,NOW);
        TooltipScroll.remember(screen,slot,ItemStack.EMPTY);
        check(near(session.offset(),12)&&near(session.requestedScale(),1.15),"same hover retains position and zoom");
        TooltipScroll.remember(screen,new Object(),ItemStack.EMPTY);
        check(near(session.offset(),0)&&near(session.requestedScale(),1),"another slot resets even when dimensions match");
        session.place(100,500,400,300,4,4,NOW);session.wheel(0,-1,false,3,3,NOW);
        TooltipScroll.remember(new Object(),slot,ItemStack.EMPTY);
        check(near(session.offset(),0)&&!session.wheel(0,-1,false,3,3,NOW),"another screen cannot reuse a stale hover");
        // A lore-only refresh preserves scroll and zoom; meaningful identity changes do not.
        var paper=new ItemStack(new net.minecraft.core.Holder.Direct<>(net.minecraft.world.item.Items.PAPER,net.minecraft.core.component.DataComponentMap.EMPTY),1);var tag=new net.minecraft.nbt.CompoundTag();tag.putString("id","TEST_ITEM");
        paper.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        var updated=paper.copy();updated.set(net.minecraft.core.component.DataComponents.LORE,new net.minecraft.world.item.component.ItemLore(java.util.List.of(net.minecraft.network.chat.Component.literal("Ends in 2s"))));
        TooltipScroll.reset();var liveSession=TooltipScroll.remember(screen,slot,paper);liveSession.place(100,500,400,300,4,4,NOW);liveSession.wheel(0,-1,false,3,3,NOW);liveSession.wheel(0,1,true,3,3,NOW);
        check(TooltipScroll.sameHoverItem(paper,updated),"lore refresh has stable SkyBlock identity before the next draw");
        TooltipScroll.remember(screen,slot,updated);check(near(liveSession.offset(),12)&&near(liveSession.requestedScale(),1.15),"countdown refresh retains scroll and zoom");
        tag.putString("variant","other");var variant=updated.copy();variant.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        check(!TooltipScroll.sameHoverItem(updated,variant),"UUID-less items with different meaningful data remain distinct");
        TooltipScroll.remember(screen,slot,variant);check(near(liveSession.offset(),0),"same slot changing to a different item resets reading");
        tag.putString("uuid","one");var unique=variant.copy();unique.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        var progress=unique.copy();tag.putInt("counter",5);progress.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        check(TooltipScroll.sameHoverItem(unique,progress),"same unique item keeps reading through progress updates");
        tag.putString("uuid","two");var replacement=progress.copy();replacement.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        check(!TooltipScroll.sameHoverItem(unique,replacement),"different UUID always resets");
        var renamed=updated.copy();renamed.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Different entry"));
        check(!TooltipScroll.sameHoverItem(updated,renamed),"different UUID-less menu entry names reset");
        var wide=new TooltipScrollState();wide.place(380,600,400,300,20,20,NOW);
        for(int i=0;i<20;i++)wide.wheel(0,1,true,3,3,NOW);
        double beforeDown=wide.scaleForWidth(380,400);wide.wheel(0,-1,true,3,3,NOW);
        check(wide.scaleForWidth(380,400)<beforeDown,"first down notch immediately changes a width-capped zoom");
        wide.place(800,600,400,300,20,20,NOW);double afterResize=wide.scaleForWidth(800,400);wide.wheel(0,-.01,true,3,3,NOW);
        check(wide.scaleForWidth(800,400)<afterResize,"trackpad reversal works after viewport/content resize");
        TooltipScroll.reset();

        // Exercise the actual wrapper with Minecraft's real default positioner, including a
        // renderer that supplies its own height. Text/images/background all see this same pose.
        var pose=new Matrix3x2fStack(8);pose.translate(7,11);var initial=new Matrix3x2f(pose);
        var renderState=new TooltipScrollState();
        var positioned=TooltipScroll.positioned(renderState,pose,DefaultTooltipPositioner.INSTANCE,400,300,NOW);
        var local=positioned.positionTooltip(400,300,380,260,160,600);
        var matrix=new Matrix3x2f(pose);var origin=pose.transformPosition(new Vector2f(local.x(),local.y()));
        check(local.x()==32&&local.y()==32&&origin.y>11&&origin.x>=7,"real positioner negative origin corrected before submission");
        positioned.positionTooltip(400,300,380,260,160,600);
        check(pose.equals(matrix,.0001f),"repeated position requests do not multiply the transformation");
        pose.set(initial);pose.pushMatrix();
        var zoomState=new TooltipScrollState();zoomState.baseScale(2);
        var zoomed=TooltipScroll.positioned(zoomState,pose,DefaultTooltipPositioner.INSTANCE,400,300,NOW);
        zoomed.positionTooltip(400,300,380,260,100,600);
        check(near(pose.m00(),2)&&zoomState.limit()>900,"zoom and actual renderer height determine reachable range");
        pose.popMatrix();check(pose.equals(initial,.0001f),"outer pose restore leaves other UI untouched");

        // A custom renderer's secondary clip must contain the entire local tooltip, even
        // though the resulting pose scrolls part of it outside the real display. Nested scopes
        // and failures must not leak those virtual dimensions into other menus or HUDs.
        check(TooltipScroll.viewportHeight(300)==300,"outside tooltip uses real viewport");
        try(var frame=TooltipScroll.frame()){
            check(TooltipScroll.viewportHeight(300)==300,"before placement still uses real viewport");
            var customPose=new Matrix3x2fStack(8);
            var custom=TooltipScroll.positioned(new TooltipScrollState(),customPose,DefaultTooltipPositioner.INSTANCE,400,300,NOW);
            var anchor=custom.positionTooltip(400,300,380,260,500,900);
            check(TooltipScroll.viewportHeight(300)>=900+96&&TooltipScroll.viewportWidth(400)>=500+96,"custom renderer has full layout space");
            int clipTop=anchor.y()-4,clipBottom=TooltipScroll.viewportHeight(300)-20;
            check(clipTop>=20&&clipBottom>=anchor.y()+900+4,"secondary clip reaches last line before outer transform");
            try(var child=TooltipScroll.frame()){
                check(TooltipScroll.viewportHeight(300)==300,"nested tooltip starts with its own viewport");
            }
            check(TooltipScroll.viewportHeight(300)>=996,"nested scope restores parent viewport");
        }
        check(TooltipScroll.viewportHeight(300)==300&&TooltipScroll.viewportWidth(400)==400,"tooltip scope restores real screen dimensions");
        try{
            try(var frame=TooltipScroll.frame()){
                var failing=TooltipScroll.positioned(new TooltipScrollState(),new Matrix3x2fStack(8),DefaultTooltipPositioner.INSTANCE,400,300,NOW);
                failing.positionTooltip(400,300,0,0,500,900);
                throw new IllegalStateException("rendering failure");
            }
        }catch(IllegalStateException expected){}
        check(TooltipScroll.viewportHeight(300)==300,"throwing renderer releases virtual viewport too");

        for(int sw:new int[]{160,320,480,960})for(int sh:new int[]{100,240,540})
            for(int width:new int[]{40,300,1200})for(int height:new int[]{9,80,500,1500})
                for(double scale:new double[]{.5,1,2}){
                    var state=new TooltipScrollState();state.baseScale(scale);
                    var p=state.place(width,height,sw,sh,-200,-1000,NOW);
                    check(p.x()>=0&&p.x()+width*p.scale()<=sw+.001,"wide tooltip fits horizontally");
                    check(p.y()>=0,"top initially visible at every GUI scale");
                    if(p.limit()>0){
                        state.wheel(0,-100000,false,3,3,NOW);
                        var end=state.place(width,height,sw,sh,10000,10000,NOW);
                        check(end.y()+height*end.scale()<=sh+.001,"bottom reachable after scroll/resize");
                    }else check(p.y()+height*p.scale()<=sh+.001,"short tooltip fits vertically");
                }

        String noamm="{\"config\":[{\"name\":\"Item Tooltip\",\"enabled\":%s,\"configSettings\":{\"Scrollable Tooltips\":%s}}]}";
        check(TooltipScroll.noammFlag(noamm.formatted("true","true")),"Noamm scroll owner detected");
        check(!TooltipScroll.noammFlag(noamm.formatted("false","true"))&&!TooltipScroll.noammFlag(noamm.formatted("true","false")),"disabled Noamm scrolling does not block DM");
        check(!TooltipScroll.noammFlag("not json")&&!TooltipScroll.noammFlag("{}"),"missing Noamm settings handled");
        String athen="{\"scrollableTooltip\":true,\"scrollableTooltip.vertical\":true,\"customTooltip\":false}";
        check(TooltipScroll.athenFlag(athen),"legacy flat Athen settings work");
        check(TooltipScroll.athenFlag("{\"@athen:data\":{\"version\":1,\"data\":"+athen+"}}"),"current versioned Athen settings detected");
        check(!TooltipScroll.athenFlag(athen.replace("\"customTooltip\":false","\"customTooltip\":true")),"custom renderer without scrolling takes precedence over Athen generic scroller");
        check(TooltipScroll.athenFlag("{\"customTooltip\":true,\"customTooltip.scroll$vertical\":true}"),"active Athen custom scroller owns input");
        check(!TooltipScroll.athenFlag("{\"@athen:data\":{}}")&&!TooltipScroll.athenFlag("nope"),"unreadable Athen settings handled");
        stickyHeader();
        targetContract();
        return checks;
    }
    private static final class TestSurface implements TooltipScroll.Surface {
        final Matrix3x2fStack pose=new Matrix3x2fStack(16);
        final java.util.Deque<int[]> clips=new java.util.ArrayDeque<>();
        final java.util.List<Mark> marks=new java.util.ArrayList<>();
        record Mark(String id,double top,double bottom,int clipTop,int clipBottom) {
            boolean visible(){return bottom>clipTop&&top<clipBottom;}
        }
        public Matrix3x2fStack pose(){return pose;}
        public int width(){return 400;}public int height(){return 300;}
        public void clip(int l,int t,int r,int b){
            if(!clips.isEmpty()){t=Math.max(t,clips.peek()[0]);b=Math.min(b,clips.peek()[1]);}
            clips.push(new int[]{t,b});
        }
        public void unclip(){clips.pop();}public void nextLayer(){}
        void mark(String id,int y,int height){
            var top=pose.transformPosition(new Vector2f(0,y));var bottom=pose.transformPosition(new Vector2f(0,y+height));
            var clip=clips.isEmpty()?new int[]{0,300}:clips.peek();
            marks.add(new Mark(id,top.y,bottom.y,clip[0],clip[1]));
        }
    }
    private static void stickyHeader(){
        var surface=new TestSurface();var state=new TooltipScrollState();
        var lines=new java.util.ArrayList<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent>();
        class Line implements net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent {
            final String id;Line(String id){this.id=id;}
            public int getWidth(net.minecraft.client.gui.Font f){return 220;}
            public int getHeight(net.minecraft.client.gui.Font f){return 10;}
            public void extractText(net.minecraft.client.gui.GuiGraphicsExtractor g,net.minecraft.client.gui.Font f,int x,int y){surface.mark(id,y,10);}
        }
        lines.add(new Line("name"));for(int i=0;i<45;i++)lines.add(new Line("body:"+i));
        TooltipScroll.Renderer renderer=(content,positioner,focused)->{
            int width=0,height=focused&&content.size()>1?0:-2;
            for(var line:content){width=Math.max(width,line.getWidth(null));height+=line.getHeight(null);}
            var anchor=positioner.positionTooltip(400,300,320,250,width,height);
            int y=anchor.y();for(int i=0;i<content.size();i++){
                var line=content.get(i);line.extractText(null,null,anchor.x(),y);
                y+=line.getHeight(null)+(i==0&&focused?2:0);
            }
        };
        Runnable draw=()->TooltipScroll.renderScoped(state,surface,null,lines,DefaultTooltipPositioner.INSTANCE,true,new TooltipScroll.Decoration(2,2),NOW,renderer);
        draw.run();
        var firstHeader=surface.marks.stream().filter(m->m.id().equals("name")&&m.visible()).findFirst().orElseThrow();
        check(firstHeader.top()>=0,"sticky header starts on screen");
        double limit=state.limit();
        check(limit>0&&state.wheel(0,-1,false,3,3,NOW),"ordinary wheel scrolls without Shift or any expansion key");
        surface.marks.clear();draw.run();
        var pinned=surface.marks.stream().filter(m->m.id().equals("name")&&m.visible()).findFirst().orElseThrow();
        check(near(pinned.top(),firstHeader.top()),"item name stays fixed as body scrolls");
        check(near(limit,state.limit()),"drawing the header cannot replace the full body's scroll range");
        for(var mark:surface.marks)if(mark.id().startsWith("body:")&&mark.visible())check(mark.clipTop()>=pinned.bottom(),"lore clips beneath the pinned name");
        state.wheel(0,-10000,false,3,3,NOW);surface.marks.clear();draw.run();
        var last=surface.marks.stream().filter(m->m.id().equals("body:44")).findFirst().orElseThrow();
        check(last.visible()&&last.bottom()<=last.clipBottom(),"last line is fully reachable at the bottom");
        check(surface.clips.isEmpty()&&surface.pose.equals(new Matrix3x2f(),.0001f),"header and body restore clip/pose");
        lines.add(new Line("expanded"));surface.marks.clear();draw.run();
        check(state.offset()>0,"expanding details preserves scroll position");
        // A fitting tooltip is scrollable too. It starts at its ordinary mouse-relative
        // position, moves to the top edge, then keeps the name pinned while the body continues.
        var fits=new TooltipScrollState();var shortLines=new java.util.ArrayList<>(lines.subList(0,18));
        Runnable drawFits=()->TooltipScroll.renderScoped(fits,surface,null,shortLines,DefaultTooltipPositioner.INSTANCE,true,new TooltipScroll.Decoration(2,2),NOW,renderer);
        surface.marks.clear();drawFits.run();
        var fitHeader=surface.marks.stream().filter(m->m.id().equals("name")&&m.visible()).findFirst().orElseThrow();
        check(fits.limit()>0,"fully fitting tooltip gets a scroll range");
        check(fitHeader.top()>6,"fitting tooltip does not jump to the top on hover");
        check(fits.wheel(0,-1,false,3,3,NOW),"fitting tooltip scrolls without Shift");
        surface.marks.clear();drawFits.run();
        var movedHeader=surface.marks.stream().filter(m->m.id().equals("name")&&m.visible()).findFirst().orElseThrow();
        check(movedHeader.top()<fitHeader.top(),"first wheel movement moves fitting tooltip upward");
        for(int n=0;n<30;n++)fits.wheel(0,-1,false,3,3,NOW);
        surface.marks.clear();drawFits.run();
        var pinnedFit=surface.marks.stream().filter(m->m.id().equals("name")&&m.visible()).findFirst().orElseThrow();
        var fittingLast=surface.marks.stream().filter(m->m.id().equals("body:16")).findFirst().orElseThrow();
        check(near(pinnedFit.top(),6),"fitting name stops at the screen edge");
        check(fittingLast.visible()&&fittingLast.top()>=fittingLast.clipTop()&&fittingLast.bottom()<=fittingLast.clipBottom(),"fitting tooltip cannot scroll its final line away");
        fits.wheel(0,10000,false,3,3,NOW);surface.marks.clear();drawFits.run();
        var restoredHeader=surface.marks.stream().filter(m->m.id().equals("name")&&m.visible()).findFirst().orElseThrow();
        check(near(fits.offset(),0)&&near(restoredHeader.top(),fitHeader.top()),"opposite wheel restores the original fitting tooltip position");
        check(surface.clips.isEmpty(),"fitting tooltip scroll leaves no stale clipping");

        // Athen's separated boxes add height even before the user expands the tooltip.
        var boundary=new TooltipScrollState();var almostFits=new java.util.ArrayList<>(lines.subList(0,28));
        TooltipScroll.renderScoped(boundary,surface,null,almostFits,DefaultTooltipPositioner.INSTANCE,false,new TooltipScroll.Decoration(12,10),NOW,renderer);
        check(boundary.limit()>0&&boundary.wheel(0,-1,false,3,3,NOW),"separated-header padding enables normal scrolling before Shift expansion");
        check(TooltipScroll.athenSeparated("{\"@athen:data\":{\"data\":{\"customTooltip\":true,\"customTooltip.tooltip$style\":1}}}"),"installed separated Athen style identified");
        check(!TooltipScroll.athenSeparated("{\"customTooltip\":false,\"customTooltip.tooltip$style\":1}"),"disabled custom style does not add padding");
        try{
            TooltipScroll.renderScoped(state,surface,null,lines,DefaultTooltipPositioner.INSTANCE,true,new TooltipScroll.Decoration(2,2),NOW,(content,positioner,focused)->{
                positioner.positionTooltip(400,300,0,0,220,500);throw new IllegalStateException("failed body renderer");
            });
        }catch(IllegalStateException expected){}
        check(surface.clips.isEmpty()&&TooltipScroll.viewportHeight(300)==300&&surface.pose.equals(new Matrix3x2f(),.0001f),"renderer failure releases body clip/frame/pose");
    }

    private static void targetContract(){
        try(var in=TooltipScrollChecks.class.getResourceAsStream("/net/minecraft/client/gui/GuiGraphicsExtractor.class")){
            check(in!=null,"compile-target GUI class available");var cn=new ClassNode();new ClassReader(in).accept(cn,0);
            var methods=cn.methods.stream().filter(m->m.name.equals("tooltip")).toList();
            check(methods.size()==1,"wrapped tooltip method is unambiguous");
            boolean positioned=false,submitted=false;int placements=0;
            for(var instruction:methods.getFirst().instructions)if(instruction instanceof MethodInsnNode call){
                if(call.owner.endsWith("/ClientTooltipPositioner")&&call.name.equals("positionTooltip")){positioned=true;placements++;}
                if(call.name.equals("extractTooltipBackground")||call.name.equals("extractText")||call.name.equals("extractImage")){
                    check(positioned,"positioner runs before every background/text/image submission");submitted=true;
                }
            }
            check(placements==1&&submitted,"native renderer uses the wrapped positioner once before drawing");
        }catch(Exception e){throw new AssertionError("Cannot check tooltip render contract",e);}
    }
}
