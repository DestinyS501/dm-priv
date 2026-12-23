package dev.dm.spotify;

import java.util.function.ToIntFunction;

/** Fit by code points, with logarithmically many width measurements. */
final class TextFit {
    static String fit(String text,int width,ToIntFunction<String> measure){
        if(width<=0)return "";
        if(measure.applyAsInt(text)<=width)return text;
        if(measure.applyAsInt("…")>width)return "";
        int low=0,high=text.codePointCount(0,text.length());
        while(low<high){
            int mid=(low+high+1)>>>1,end=text.offsetByCodePoints(0,mid);
            if(measure.applyAsInt(text.substring(0,end)+"…")<=width)low=mid;else high=mid-1;
        }
        int end=text.offsetByCodePoints(0,low);
        if(end>0&&text.charAt(end-1)=='§')end--;
        return text.substring(0,end)+"…";
    }
    static String preview(String text,int limit){
        int count=text.codePointCount(0,text.length());
        return count<=limit?text:text.substring(0,text.offsetByCodePoints(0,Math.max(0,limit-1)))+"…";
    }
}
