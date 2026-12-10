package dev.dm.spotify;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import java.util.*;
import java.util.function.Predicate;

/** CPU experiment on actual palette storage. Not a Hypixel or FPS measurement. Never packaged. */
public final class HollowsScanBenchmark {
    public static void main(String[] args){
        SharedConstants.tryDetectVersion();Bootstrap.bootStrap();
        measure("ordinary stone",Blocks.STONE.defaultBlockState(),false);
        measure("sparse candidate sections",Blocks.STONE.defaultBlockState(),true);
        measure("dense false anchors",Blocks.WOOL.red().defaultBlockState(),false);
    }
    private static void measure(String label,BlockState initial,boolean sparse){
        var states=new PalettedContainer<BlockState>(initial,Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY));
        if(sparse)states.set(1,8,8,Blocks.QUARTZ_PILLAR.defaultBlockState());
        var view=new HollowsScanner.View(){
            public int chunkX(){return 20;}public int chunkZ(){return 40;}
            public int minSection(){return 2;}public int sectionCount(){return 10;}
            public boolean candidates(int section,Predicate<BlockState> predicate){return states.maybeHas(predicate);}
            public BlockState block(int x,int y,int z){return states.get(x,y&15,z);}
        };
        var samples=new ArrayList<Long>();long reads=0;
        for(int run=0;run<80;run++){
            var queue=new HollowsScanQueue();queue.offer(1,view,()->new HollowsScanner(view,k->true));
            while(queue.pending()>0){
                long start=System.nanoTime();queue.step(f->{});long elapsed=System.nanoTime()-start;
                if(run>=20)samples.add(elapsed);
            }
            if(run>=20)reads+=queue.reads();
        }
        samples.sort(Long::compare);
        double average=samples.stream().mapToLong(Long::longValue).average().orElse(0)/1e6;
        System.out.printf(Locale.ROOT,"%s: %,d reads, %,d slices; mean %.3f ms, p95 %.3f ms, max %.3f ms. Local CPU only; not FPS.%n",
            label,reads,samples.size(),average,samples.get((int)(samples.size()*.95))/1e6,samples.getLast()/1e6);
    }
}
