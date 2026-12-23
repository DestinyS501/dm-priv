package dev.dm.spotify;

/** Ignore brief sidebar gaps without delaying activation, disabling, or world changes. */
final class PalettePresence {
    private Object world;
    private boolean active;
    private int misses;
    boolean update(Object nextWorld,boolean allowed,boolean seen){
        if(nextWorld!=world||!allowed){world=nextWorld;misses=0;active=allowed&&seen;}
        else if(seen){active=true;misses=0;}
        else if(++misses>=3)active=false;
        return active;
    }
}
