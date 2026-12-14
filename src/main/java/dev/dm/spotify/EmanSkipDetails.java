package dev.dm.spotify;

import java.util.Locale;

/** Advisory text only: damage ticks and distance are not evidence of ferocity activation. */
final class EmanSkipDetails {
    static String line(EmanSkipState.Cue cue,boolean reminder,boolean showDistance,double distance){
        if(cue==EmanSkipState.Cue.NONE)return "";
        boolean check=reminder&&switch(cue){case FT,DUPLEX,CRIMSON,KATANA->true;default->false;};
        String range=showDistance&&Double.isFinite(distance)&&distance>=0?String.format(Locale.ROOT,"Boss: %.1f blocks",distance):"";
        return check?(range.isEmpty()?"Check damage ticks":"Check damage ticks · "+range):range;
    }
}
