package dev.dm.spotify;

import java.util.regex.Pattern;

/** Server confirmation parser and bounded, real-time title lifetime. */
final class LoadoutNotice {
    private static final Pattern EQUIPPED=Pattern.compile("^You equipped ([^\\r\\n]{1,64})!$");
    private String name="";
    private long shownAt;
    private boolean shown;
    static String parse(String text){
        if(text==null||text.length()>512)return "";
        var match=EQUIPPED.matcher(text.replaceAll("§.","").strip());
        return match.matches()?match.group(1).strip():"";
    }
    boolean observe(String text,long now){
        String next=parse(text);if(next.isEmpty())return false;
        if(shown&&next.equals(name)&&now>=shownAt&&now-shownAt<250_000_000L)return false;
        name=next;shownAt=now;shown=true;return true;
    }
    String name(){return name;}
    static double seconds(double n){return Double.isFinite(n)?Math.clamp(n,.4,4):1.2;}
    double alpha(long now,double seconds){
        if(!shown||now<shownAt)return 0;
        double age=(now-shownAt)/1e9,duration=seconds(seconds);
        if(age>=duration)return 0;
        return Math.min(1,Math.min(age/.05,(duration-age)/.15));
    }
    void clear(){name="";shownAt=0;shown=false;}
}
