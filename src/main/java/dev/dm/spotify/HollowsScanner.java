package dev.dm.spotify;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.*;

/** Resumable scan of one already loaded chunk. No world access, chunk requests or worker threads. */
final class HollowsScanner {
    interface View {
        int chunkX();int chunkZ();int minSection();int sectionCount();
        boolean candidates(int section,Predicate<BlockState> predicate);
        BlockState block(int x,int absoluteY,int z);
    }
    record Find(HollowsLandmark kind,Vec3 position) {}
    private final View view;
    private final List<HollowsSignatures.Pattern> patterns;
    private final boolean grotto;
    private final Predicate<BlockState> candidates;
    private final EnumSet<HollowsLandmark> foundKinds=EnumSet.noneOf(HollowsLandmark.class);
    private static final class GemCluster {final Vec3 first;int count=1;GemCluster(Vec3 first){this.first=first;}}
    private final List<GemCluster> gemClusters=new ArrayList<>();
    private int section,index,patternIndex,columnIndex,baseY;
    private boolean checked,grottoReported;
    private BlockState anchorState;
    private HollowsSignatures.Pattern matching;
    HollowsScanner(View view,Predicate<HollowsLandmark> enabled){
        this.view=view;
        patterns=HollowsSignatures.ALL.stream().filter(p->enabled.test(p.kind())).toList();
        grotto=enabled.test(HollowsLandmark.GROTTO);
        var anchors=new HashSet<Block>();for(var p:patterns)anchors.add(p.anchorCell().block());
        if(grotto){anchors.add(Blocks.STAINED_GLASS.magenta());anchors.add(Blocks.STAINED_GLASS_PANE.magenta());}
        candidates=state->anchors.contains(state.getBlock());
        if(patterns.isEmpty()&&!grotto)section=view.sectionCount();
    }
    boolean done(){return section>=view.sectionCount();}
    int step(int budget,long deadline,Consumer<Find> found){return step(budget,deadline,System::nanoTime,found);}
    int step(int budget,long deadline,LongSupplier clock,Consumer<Find> found){
        int reads=0;
        while(!done()&&reads<budget&&clock.getAsLong()<deadline){
            int y=(view.minSection()+section)*16+(index>>8),x=index&15,z=(index>>4)&15;
            if(!checked){
                checked=true;int low=(view.minSection()+section)*16;
                if(low>215||low+15<31||!view.candidates(section,candidates)){nextSection();continue;}
            }
            int worldX=view.chunkX()*16+x,worldZ=view.chunkZ()*16+z;
            if(worldX<202||worldX>823||worldZ<202||worldZ>823||y<31||y>215){nextCell();continue;}
            if(anchorState==null){
                anchorState=view.block(x,y,z);reads++;
                if(grotto&&!grottoReported&&y<=188&&HollowsSignatures.jasper(anchorState)&&!HollowsSignatures.nucleus(worldX,worldZ)){
                    var pos=new Vec3(worldX+.5,y,worldZ+.5);
                    GemCluster cluster=null;
                    for(var c:gemClusters)if(pos.distanceToSqr(c.first)<=32*32){cluster=c;break;}
                    if(cluster==null){if(gemClusters.size()<8)gemClusters.add(new GemCluster(pos));}
                    else if(++cluster.count>=3){grottoReported=true;found.accept(new Find(HollowsLandmark.GROTTO,cluster.first));}
                }
            }
            while(patternIndex<patterns.size()){
                var p=patterns.get(patternIndex);
                if(matching==null){
                    baseY=y-p.anchor();
                    if(foundKinds.contains(p.kind())||!p.anchorCell().matches(anchorState)||baseY<31||baseY>188
                        ||!p.quarter().contains(worldX,baseY,worldZ)||!HollowsMemory.inBounds(p.marker(worldX,baseY,worldZ))
                        ||baseY<view.minSection()*16||baseY+p.column().length>(view.minSection()+view.sectionCount())*16){
                        patternIndex++;continue;
                    }
                    matching=p;columnIndex=0;
                }
                boolean matches=true;
                while(columnIndex<p.column().length){
                    var cell=p.column()[columnIndex];
                    if(cell==null||columnIndex==p.anchor()){columnIndex++;continue;}
                    if(reads>=budget||clock.getAsLong()>=deadline)return reads;
                    var state=view.block(x,baseY+columnIndex,z);reads++;
                    if(!cell.matches(state)){matches=false;break;}
                    columnIndex++;
                }
                if(matches){foundKinds.add(p.kind());found.accept(new Find(p.kind(),p.marker(worldX,baseY,worldZ)));}
                matching=null;patternIndex++;
            }
            nextCell();
        }
        return reads;
    }
    private void nextCell(){anchorState=null;matching=null;patternIndex=0;if(++index==4096)nextSection();}
    private void nextSection(){section++;index=0;checked=false;anchorState=null;matching=null;patternIndex=0;}
}
