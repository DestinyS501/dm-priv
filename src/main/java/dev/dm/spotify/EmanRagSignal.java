package dev.dm.spotify;

/** Server Ragnarock activation sound; unrelated sounds and other positions do not confirm a buff. */
final class EmanRagSignal {
    static boolean matches(String sound,float pitch,double squaredDistance,boolean holding){
        return holding&&"minecraft:entity.wolf.death".equals(sound)
            &&Float.isFinite(pitch)&&(Math.abs(pitch-94f/63f)<.0002f||Math.abs(pitch-1.5f)<.0002f)
            &&Double.isFinite(squaredDistance)&&squaredDistance>=0&&squaredDistance<=6.25;
    }
}
