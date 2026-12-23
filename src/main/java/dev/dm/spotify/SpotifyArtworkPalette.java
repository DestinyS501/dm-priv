package dev.dm.spotify;

import java.awt.image.BufferedImage;
import java.awt.Color;

/** A small once-per-cover hue histogram. Never used on the render thread. */
final class SpotifyArtworkPalette {
    private SpotifyArtworkPalette() {}
    static final int[] FALLBACK={0x637D8B,0x982647};
    static int[] sample(BufferedImage image){
        double[] weights=new double[12];double[][] rgb=new double[12][3];
        double[] neutral=new double[3];int count=0;
        int stepX=Math.max(1,image.getWidth()/24),stepY=Math.max(1,image.getHeight()/24);
        for(int y=0;y<image.getHeight();y+=stepY)for(int x=0;x<image.getWidth();x+=stepX){
            int pixel=image.getRGB(x,y);if((pixel>>>24)<128)continue;
            int r=pixel>>16&255,g=pixel>>8&255,b=pixel&255;float[] hsv=Color.RGBtoHSB(r,g,b,null);
            neutral[0]+=r;neutral[1]+=g;neutral[2]+=b;count++;
            // White/grey pixels must not overwhelm the actual accent hue (or become a red hue bin).
            if(hsv[2]<.1||hsv[1]<.18)continue;int bin=Math.min(11,(int)(hsv[0]*12));double weight=hsv[1]*hsv[2];
            weights[bin]+=weight;rgb[bin][0]+=r*weight;rgb[bin][1]+=g*weight;rgb[bin][2]+=b*weight;
        }
        int first=-1,second=-1;
        for(int i=0;i<12;i++)if(weights[i]>0&&(first<0||weights[i]>weights[first]))first=i;
        if(first<0){
            if(count==0)return FALLBACK.clone();
            int grey=average(neutral,count);return new int[]{grey,blend(grey,0x000000,.28)};
        }
        for(int i=0;i<12;i++){int distance=Math.min(Math.abs(i-first),12-Math.abs(i-first));if(distance>=2&&weights[i]>0&&(second<0||weights[i]>weights[second]))second=i;}
        int primary=average(rgb[first],weights[first]);int secondary=second<0?blend(primary,0x000000,.28):average(rgb[second],weights[second]);
        return new int[]{primary,secondary};
    }
    private static int average(double[] rgb,double weight){return ((int)(rgb[0]/weight)<<16)|((int)(rgb[1]/weight)<<8)|(int)(rgb[2]/weight);}
    static int blend(int a,int b,double amount){int out=0;amount=Math.clamp(amount,0,1);for(int shift:new int[]{16,8,0})out|=(int)Math.round((a>>shift&255)*(1-amount)+(b>>shift&255)*amount)<<shift;return out;}
    static int darkTint(int color,double strength){return blend(0x202022,blend(color,0x181818,.30),strength);}
}
