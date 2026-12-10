package dev.dm.spotify;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

final class HollowsScanChecks {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError("Hollows scan: "+message);}
    static class View implements HollowsScanner.View {
        final int cx,cz;final Map<Integer,BlockState> cells=new HashMap<>();int reads,palettes;
        View(int cx,int cz){this.cx=cx;this.cz=cz;}
        public int chunkX(){return cx;}public int chunkZ(){return cz;}
        public int minSection(){return 2;}public int sectionCount(){return 10;}
        void put(int x,int y,int z,BlockState state){cells.put(y*256+z*16+x,state);}
        public BlockState block(int x,int y,int z){
            if(x<0||x>15||z<0||z>15||y<32||y>=192)throw new AssertionError("Out of loaded view");
            reads++;return cells.getOrDefault(y*256+z*16+x,Blocks.AIR.defaultBlockState());
        }
        public boolean candidates(int section,Predicate<BlockState> predicate){
            palettes++;int low=(minSection()+section)*16;
            return cells.entrySet().stream().anyMatch(e->e.getKey()/256>=low&&e.getKey()/256<low+16&&predicate.test(e.getValue()));
        }
    }
    private static View fixture(HollowsSignatures.Pattern p,int base){
        int cx=p.quarter()==HollowsSignatures.Quarter.GOBLIN_HOLDOUT?20:40;
        int cz=p.quarter()==HollowsSignatures.Quarter.PRECURSOR_REMNANTS||p.quarter()==HollowsSignatures.Quarter.GOBLIN_HOLDOUT?40:20;
        var view=new View(cx,cz);
        for(int i=0;i<p.column().length;i++){
            var c=p.column()[i];if(c==null)continue;
            var state=c.block().defaultBlockState();if(c.slab()!=null)state=state.setValue(SlabBlock.TYPE,c.slab());
            view.put(3,base+i,7,state);
        }
        return view;
    }
    private static List<HollowsScanner.Find> scan(View view,Predicate<HollowsLandmark> enabled,int budget){
        var scanner=new HollowsScanner(view,enabled);var found=new ArrayList<HollowsScanner.Find>();
        boolean bounded=true;int work=0,slices=0,initialReads=view.reads;
        while(!scanner.done()&&slices++<100000){
            int before=view.reads,used=scanner.step(budget,Long.MAX_VALUE,()->0L,found::add);
            bounded&=used<=budget&&used==view.reads-before;work+=used;
        }
        check(scanner.done(),"scan finishes");check(bounded&&work==view.reads-initialReads,"all block reads count toward slice budget");return found;
    }
    static int run(){
        checks=0;
        for(var p:HollowsSignatures.ALL){
            var view=fixture(p,63); // Every variant spans a section boundary.
            var found=scan(view,k->k==p.kind(),7);
            var expected=p.marker(view.cx*16+3,63,view.cz*16+7);
            check(found.size()==1&&found.getFirst().kind()==p.kind()&&found.getFirst().position().equals(expected),p.id()+" cross-section signature and offset");
            view=fixture(p,63);
            int wrong=0;while(wrong==p.anchor()||p.column()[wrong]==null)wrong++;
            view.put(3,63+wrong,7,Blocks.AIR.defaultBlockState());
            check(scan(view,k->k==p.kind(),31).isEmpty(),p.id()+" partial pattern is rejected");
            view=fixture(p,63);
            check(scan(view,k->false,31).isEmpty()&&view.reads==0,p.id()+" individual opt-out avoids reads");
        }
        var hole=HollowsSignatures.ALL.stream().filter(p->p.id().equals("CORLEONE_HOLE")).findFirst().orElseThrow();
        var wrongSlab=fixture(hole,63);wrongSlab.put(3,63,7,Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
        check(scan(wrongSlab,k->true,31).isEmpty(),"Corleone needs a double slab, not just the same block ID");
        var king=HollowsSignatures.ALL.getFirst();var right=fixture(king,63);var wrongQuarter=new View(40,20);wrongQuarter.cells.putAll(right.cells);
        check(scan(wrongQuarter,k->true,31).isEmpty(),"wrong quadrant rejected");
        var outside=new View(0,0);outside.cells.putAll(right.cells);
        check(scan(outside,k->true,31).isEmpty()&&outside.reads==0,"unrelated world coordinates rejected without block reads");
        var empty=new View(20,20);check(scan(empty,k->true,8).isEmpty()&&empty.reads==0,"palettes skip empty/ordinary sections");
        var grotto=new View(20,20);grotto.put(1,63,1,Blocks.STAINED_GLASS.magenta().defaultBlockState());
        grotto.put(2,64,1,Blocks.STAINED_GLASS_PANE.magenta().defaultBlockState());
        check(scan(grotto,k->true,31).isEmpty(),"two isolated Jasper blocks are not a grotto");
        grotto.put(3,64,1,Blocks.STAINED_GLASS.magenta().defaultBlockState());
        var gems=scan(grotto,k->true,31);check(gems.size()==1&&gems.getFirst().kind()==HollowsLandmark.GROTTO,"cross-section Jasper cluster found once");
        var nucleus=new View(32,32);nucleus.cells.putAll(grotto.cells);
        check(scan(nucleus,k->true,31).isEmpty(),"Nucleus decorations excluded from grotto detection");
        var noisy=new View(20,20);noisy.put(1,35,1,Blocks.STAINED_GLASS.magenta().defaultBlockState());
        for(int x=1;x<=3;x++)noisy.put(x,110,1,Blocks.STAINED_GLASS.magenta().defaultBlockState());
        check(scan(noisy,k->true,31).size()==1,"an isolated Jasper block cannot mask a separate valid cluster");
        var expired=fixture(king,63);var scanner=new HollowsScanner(expired,k->true);
        check(scanner.step(100,10,()->10L,f->{throw new AssertionError();})==0&&expired.reads==0,"expired slice makes no reads");
        check(scanner.step(0,Long.MAX_VALUE,()->0L,f->{throw new AssertionError();})==0,"zero read budget is honored");
        var clock=new java.util.concurrent.atomic.AtomicLong();
        scanner.step(100,350_000L,()->clock.getAndAdd(100_000L),f->{});
        check(expired.reads<=4&&!scanner.done(),"wall-time deadline suspends an active scan");
        queue();fusion();return checks;
    }
    private static void queue(){
        var queue=new HollowsScanQueue();var identity=new Object();var calls=new AtomicInteger();
        java.util.function.Supplier<HollowsScanner> factory=()->{calls.incrementAndGet();return new HollowsScanner(new View(20,20),k->true);};
        check(queue.offer(1,identity,factory),"received chunk queued");
        check(!queue.offer(1,identity,factory)&&calls.get()==0,"duplicate load does not restart job; allocation waits for a scan slice");
        queue.step(()->0L,f->{});check(queue.pending()==0&&queue.completed()==1&&calls.get()==1,"completed chunk remains cached");
        check(!queue.offer(1,identity,factory),"completed chunk is not repeatedly scanned");
        check(queue.offer(1,new Object(),factory)&&queue.pending()==1,"new chunk identity at same coordinates rescans");
        queue.remove(1);check(queue.pending()==0&&queue.completed()==0,"unload cancels queued chunk and drops reference");
        var dangerous=new View(20,20){
            public boolean candidates(int section,Predicate<BlockState> predicate){return true;}
            public BlockState block(int x,int y,int z){throw new AssertionError("Unloaded chunk read");}
        };
        queue.offer(2,dangerous,()->new HollowsScanner(dangerous,k->true));queue.remove(2);queue.step(()->0L,f->{});
        check(queue.pending()==0,"unloaded chunks never scanned");
        for(int i=0;i<HollowsScanQueue.CAPACITY;i++)queue.offer(i,new Object(),factory);
        check(queue.pending()==HollowsScanQueue.CAPACITY&&!queue.offer(-1,new Object(),factory),"queue capacity bounded");
        queue.step(()->0L,f->{});check(queue.completed()==HollowsScanQueue.JOB_BUDGET,"per-tick job limit bounds palette-only work");
        queue.clear();check(queue.pending()==0&&queue.completed()==0&&queue.reads()==0,"lobby reset clears work, cache and counters");
        var p=HollowsSignatures.ALL.getFirst();var view=fixture(p,63);queue.offer(1,view,()->new HollowsScanner(view,k->true));
        queue.step(()->0L,f->{});check(view.reads<=HollowsScanQueue.READ_BUDGET&&queue.reads()==view.reads,"queue also bounds actual reads");
        queue.clear();queue.step(()->0L,f->{throw new AssertionError("Stale waypoint");});check(queue.reads()==0,"cleared jobs cannot emit stale waypoints");
    }
    private static void fusion(){
        var memory=new HollowsMemory();memory.session(new Object(),"mini1");
        var room=new Vec3(650,80,330);var npc=room.add(3,0,4);
        memory.observe(HollowsLandmark.DIVAN,null,HollowsMemory.Evidence.HEARD);
        check(memory.observe(HollowsLandmark.DIVAN,room,HollowsMemory.Evidence.SCAN),"terrain locates heard-only record");
        check(memory.observe(HollowsLandmark.DIVAN,npc,HollowsMemory.Evidence.NPC)&&memory.markers().size()==1,"NPC refines scan without duplicate");
        check(!memory.observe(HollowsLandmark.DIVAN,room,HollowsMemory.Evidence.SCAN)&&memory.markers().getFirst().position().equals(npc),"scan cannot move a confirmed NPC marker");
        check(!memory.observe(HollowsLandmark.DIVAN,room,HollowsMemory.Evidence.AREA),"area fallback cannot downgrade confirmed marker");
        memory.observe(HollowsLandmark.CORLEONE,room,HollowsMemory.Evidence.SCAN);
        memory.observe(HollowsLandmark.CORLEONE,room.add(120,0,0),HollowsMemory.Evidence.SCAN);
        memory.observe(HollowsLandmark.CORLEONE,npc,HollowsMemory.Evidence.NPC);
        check(memory.markers().stream().filter(m->m.kind()==HollowsLandmark.CORLEONE).count()==2,"distinct Corleone rooms stay separate and sightings merge locally");
        check(memory.session(new Object(),"mini2")&&memory.markers().isEmpty(),"scan discoveries never carry into next lobby");
    }
}
