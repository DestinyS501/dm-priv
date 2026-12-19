package dev.dm.spotify;

/** Per-render-state classification; no entity references survive deferred submission. */
public interface HurtFlashState {
    boolean dm$hurtFlashMob();
    void dm$hurtFlashMob(boolean mob);
}
