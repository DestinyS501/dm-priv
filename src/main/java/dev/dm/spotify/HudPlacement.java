package dev.dm.spotify;

/** Shared positioning behavior; centering does not depend on any particular HUD's save format. */
final class HudPlacement {
    /** Keep editor controls on the opposite half from the HUD, including top-centred Spotify. */
    static int toolbarY(int[] bounds,int height){return bounds[1]+bounds[3]/2<height/2?Math.max(6,height-25):6;}
    static void snapX(HudStudio.Model model,int w,int h){
        if(model.canCenterX())model.centerX(true,w,h);
        else{var b=model.bounds(w,h);boolean keepY=model.canCenterY()&&model.centerY();model.moveTo((w-b[2])/2d,b[1],w,h);if(keepY)model.centerY(true,w,h);}
    }
    static void snapY(HudStudio.Model model,int w,int h){
        if(model.canCenterY())model.centerY(true,w,h);
        else{var b=model.bounds(w,h);boolean keepX=model.canCenterX()&&model.centerX();model.moveTo(b[0],(h-b[3])/2d,w,h);if(keepX)model.centerX(true,w,h);}
    }
    static void drag(HudStudio.Model model,double left,double top,int w,int h){
        var b=model.bounds(w,h);
        boolean keepX=model.canCenterX()&&model.centerX()&&Math.abs(left-b[0])<3;
        boolean keepY=model.canCenterY()&&model.centerY()&&Math.abs(top-b[1])<3;
        if(model.canCenterX()&&model.centerX()&&!keepX)model.centerX(false,w,h);
        if(model.canCenterY()&&model.centerY()&&!keepY)model.centerY(false,w,h);
        model.moveTo(keepX?b[0]:left,keepY?b[1]:top,w,h);
        if(keepX)model.centerX(true,w,h);if(keepY)model.centerY(true,w,h);
    }
    /** Wheel/trackpad resize: fractional deltas give proportional steps; always within bounds. */
    static double resize(double scale,double wheel,double step,double min,double max){
        if(!Double.isFinite(wheel)||!Double.isFinite(scale))return Math.clamp(Double.isFinite(scale)?scale:min,min,max);
        return Math.clamp(scale+wheel*step,min,max);
    }
}
