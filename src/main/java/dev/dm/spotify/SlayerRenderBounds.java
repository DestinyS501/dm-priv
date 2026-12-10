package dev.dm.spotify;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Reject inactive/parked targets and avoid interpolating across server teleports. */
final class SlayerRenderBounds {
    static boolean drawable(boolean inactive,Vec3 position,Vec3 observer,AABB box){
        if(inactive||!position.isFinite()||!observer.isFinite())return false;
        if(!Double.isFinite(box.minX)||!Double.isFinite(box.minY)||!Double.isFinite(box.minZ)
            ||!Double.isFinite(box.maxX)||!Double.isFinite(box.maxY)||!Double.isFinite(box.maxZ))return false;
        if(box.getXsize()<=0||box.getYsize()<=0||box.getZsize()<=0
            ||box.getXsize()>16||box.getYsize()>16||box.getZsize()>16)return false;
        return Math.abs(position.y-observer.y)<=48&&position.distanceToSqr(observer)<=96*96;
    }
    static AABB interpolate(AABB box,Vec3 previous,Vec3 current,float partial){
        // An inactive boss can be parked out of view and later returned in one update.
        // Snapping a teleport prevents a frame-long tracer sweeping through that path.
        if(!previous.isFinite()||previous.distanceToSqr(current)>8*8)return box;
        double t=Float.isFinite(partial)?Math.max(0,Math.min(1,partial)):1;
        return box.move(previous.add(current.subtract(previous).scale(t)).subtract(current));
    }
}
