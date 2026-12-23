package dev.dm.spotify;

/** Percent settings; inclusive observed range with optional bounded crossing tolerance. */
record RngAlertRange(double minimum,double maximum,double crossingTolerance) {
    static final RngAlertRange DEFAULT=new RngAlertRange(69.9,70.1,.4);
    RngAlertRange {
        minimum=Double.isFinite(minimum)?Math.clamp(minimum,0,100):69.9;
        maximum=Double.isFinite(maximum)?Math.clamp(maximum,0,100):70.1;
        if(minimum>maximum){double swap=minimum;minimum=maximum;maximum=swap;}
        crossingTolerance=Double.isFinite(crossingTolerance)?Math.clamp(crossingTolerance,0,5):.4;
    }
    boolean near(double ratio){return ratio>=minimum/100-1e-10&&ratio<=maximum/100+1e-10;}
    boolean crossed(double before,double after){double middle=(minimum+maximum)/200;return before<middle&&after>=middle&&after<=Math.min(100,maximum+crossingTolerance)/100+1e-10;}
    double resetBelow(){return minimum==69.9&&maximum==70.1?.60:Math.max(0,minimum-10)/100;}
    long sample(long goal){return Math.round(goal*(minimum+maximum)/200);}
}
