package dev.dm.spotify;

import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.BiConsumer;

/**
 * Landmark NPCs whose name tag has loaded, waiting to be seen in person: on screen (inside the
 * camera's field of view, no menu open, HUD shown), within vanilla name-tag distance, with the
 * name tag rendered and an unobstructed sight line. Only then is their position used.
 * Work per call is bounded; nothing here touches blocks other than the single sight line.
 */
final class HollowsSightings {
    static final double SIGHT_RANGE=64;
    static final int CAPACITY=32;
    interface Probe {
        /** null when the entity is gone or no longer matches. */
        Vec3 position(int id);
        double distanceSquared(Vec3 position);
        /** On screen and unobstructed from the camera; called only within range. */
        boolean visible(int id);
    }
    /**
     * Whether a point lies inside the camera's view: in front of it and within the vertical and
     * horizontal field of view (with a small margin inside the screen edge). Forward, up and left
     * are the camera's unit basis vectors. Pure, so it is tested.
     */
    static boolean inView(Vec3 camera,Vec3 forward,Vec3 up,Vec3 left,Vec3 target,double verticalFovDegrees,double aspect){
        Vec3 d=target.subtract(camera);
        double z=d.dot(forward);if(!(z>0.05))return false;
        double tanV=Math.tan(Math.toRadians(verticalFovDegrees)/2)*0.95,tanH=tanV*aspect;
        return Math.abs(d.dot(up)/z)<=tanV&&Math.abs(d.dot(left)/z)<=tanH;
    }
    private final Map<Integer,HollowsLandmark> pending=new LinkedHashMap<>();
    int size(){return pending.size();}
    void clear(){pending.clear();}
    void remove(int id){pending.remove(id);}
    boolean offer(int id,HollowsLandmark kind){
        if(kind==null){pending.remove(id);return false;}
        if(!pending.containsKey(id)&&pending.size()>=CAPACITY)return false;
        pending.put(id,kind);return true;
    }
    /** Checks at most {@code budget} sight lines, rotating so one hidden NPC cannot starve others. */
    int step(int budget,Probe probe,BiConsumer<HollowsLandmark,Vec3> seen){
        int lines=0;var order=new ArrayList<>(pending.entrySet());
        for(var entry:order){
            if(lines>=budget)break;
            int id=entry.getKey();Vec3 at=probe.position(id);
            if(at==null){pending.remove(id);continue;}
            if(probe.distanceSquared(at)>SIGHT_RANGE*SIGHT_RANGE)continue;
            lines++;
            if(probe.visible(id)){pending.remove(id);seen.accept(entry.getValue(),at);}
            else{pending.remove(id);pending.put(id,entry.getValue());} // Retry later, behind the others.
        }
        return lines;
    }
}
