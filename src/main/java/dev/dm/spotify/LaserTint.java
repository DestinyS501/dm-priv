package dev.dm.spotify;

/** A submission-only scope. Colours are captured by vanilla's deferred beam geometry. */
public final class LaserTint {
    private static final class Slot {int color;float width=1;}
    private static final ThreadLocal<Slot> CURRENT=ThreadLocal.withInitial(Slot::new);
    public static int enter(int color){var slot=CURRENT.get();int old=slot.color;slot.color=color;return old;}
    public static void leave(int previous){CURRENT.get().color=previous;}
    public static double validWidth(double width){return Double.isFinite(width)?Math.clamp(width,1,4):2;}
    public static float enterWidth(float width){var slot=CURRENT.get();float old=slot.width;slot.width=(float)validWidth(width);return old;}
    public static void leaveWidth(float previous){CURRENT.get().width=previous;}
    public static float radius(float original){var slot=CURRENT.get();return slot.color==0?original:original*slot.width;}
    public static int channel(int original,int shift){int color=CURRENT.get().color;return color==0?original:(color>>>shift)&255;}
}
