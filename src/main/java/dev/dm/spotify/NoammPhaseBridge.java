package dev.dm.spotify;

import java.lang.reflect.Field;

/** Read-only access to Noamm's global dungeon/boss phase detector. */
final class NoammPhaseBridge {
    private static boolean attempted;
    private static Field phase;
    // null means Noamm isn't available, false includes its explicit unknown/non-P5 state.
    static Boolean isP5() {
        try {
            if (!attempted) {
                attempted=true;
                phase=Class.forName("com.github.noamm9.utils.location.LocationUtils").getField("F7Phase");
            }
            if(phase==null)return null;
            return Integer.valueOf(5).equals(phase.get(null));
        } catch(ReflectiveOperationException | LinkageError e) { phase=null;return null; }
    }
}
