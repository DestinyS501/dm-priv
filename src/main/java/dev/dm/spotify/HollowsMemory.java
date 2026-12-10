package dev.dm.spotify;

import net.minecraft.world.phys.Vec3;
import java.util.*;

/**
 * One lobby only. Lower-confidence evidence never replaces a stronger record.
 * HEARD records have no position: NPC dialogue proves contact, not where the NPC is.
 */
final class HollowsMemory {
    /** Ordered weakest to strongest. */
    enum Evidence { HEARD, AREA, SCAN, NPC, FIXED }
    record Marker(HollowsLandmark kind,Vec3 position,Evidence evidence,int number) {
        boolean located(){return position!=null;}
    }
    private final List<Marker> markers=new ArrayList<>();
    private final Set<String> regions=new LinkedHashSet<>();
    private Object world;
    private String server="";
    boolean session(Object level,String id){
        boolean changed=world!=level||!server.isEmpty()&&!id.isEmpty()&&!server.equals(id);
        if(changed){markers.clear();regions.clear();server="";}
        world=level;if(!id.isEmpty())server=id;
        return changed;
    }
    static boolean inBounds(Vec3 p){return p.isFinite()&&p.x>=202&&p.x<=823&&p.z>=202&&p.z<=823&&p.y>=31&&p.y<=188;}
    boolean observe(HollowsLandmark kind,Vec3 position,Evidence evidence){
        if(kind==null||evidence==null)return false;
        if(position==null){
            if(evidence!=Evidence.HEARD)return false;
            if(markers.stream().anyMatch(m->m.kind==kind))return false; // Any record already covers it.
            markers.add(new Marker(kind,null,evidence,1));return true;
        }
        if(evidence==Evidence.HEARD||!inBounds(position))return false;
        int index=-1;double nearest=Double.MAX_VALUE;
        for(int i=0;i<markers.size();i++){
            var marker=markers.get(i);if(marker.kind!=kind)continue;
            if(!marker.located()){if(index<0){index=i;}continue;}
            double distance=marker.position.distanceToSqr(position);
            if((!kind.multiple||distance<72*72)&&distance<nearest){nearest=distance;index=i;}
        }
        if(index>=0){
            var old=markers.get(index);
            if(old.located()&&evidence.ordinal()<=old.evidence.ordinal())return false;
            markers.set(index,new Marker(kind,position,evidence,old.number));return true;
        }
        if(markers.size()>=48)return false;
        int number=(int)markers.stream().filter(m->m.kind==kind).count()+1;
        markers.add(new Marker(kind,position,evidence,number));return true;
    }
    boolean region(String name){return name!=null&&HollowsLandmark.REGIONS.contains(name)&&regions.add(name);}
    List<String> regions(){return List.copyOf(regions);}
    List<Marker> markers(){return List.copyOf(markers);}
    void clear(){markers.clear();regions.clear();}
}
