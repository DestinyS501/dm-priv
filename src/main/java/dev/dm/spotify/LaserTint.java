package dev.dm.spotify;

/** A submission-only scope. Colours are captured by vanilla's deferred beam geometry. */
public final class LaserTint {
    private static final class Slot {int color;}
    private static final ThreadLocal<Slot> CURRENT=ThreadLocal.withInitial(Slot::new);
    public static int enter(int color){var slot=CURRENT.get();int old=slot.color;slot.color=color;return old;}
    public static void leave(int previous){CURRENT.get().color=previous;}
    public static int channel(int original,int shift){int color=CURRENT.get().color;return color==0?original:(color>>>shift)&255;}
}
