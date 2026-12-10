package dev.dm.spotify;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class CorpseHighlight {
    static AABB bounds(AABB box,Vec3 position){
        if(!position.isFinite()||!Double.isFinite(box.minX)||!Double.isFinite(box.minY)||!Double.isFinite(box.minZ)
            ||!Double.isFinite(box.maxX)||!Double.isFinite(box.maxY)||!Double.isFinite(box.maxZ))return null;
        if(box.getXsize()>4||box.getYsize()>4||box.getZsize()>4)return null;
        // Marker armour stands can have a zero-sized hitbox despite their visible equipment.
        if(box.getXsize()<.1||box.getYsize()<.1||box.getZsize()<.1)
            return new AABB(position.x-.45,position.y,position.z-.45,position.x+.45,position.y+.9,position.z+.45);
        return box.inflate(.12,.06,.12);
    }
}
