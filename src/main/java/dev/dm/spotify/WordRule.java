package dev.dm.spotify;

import java.util.*;

/** Local visual preference, never sent to a server. Empty replacement means recolour the match. */
final class WordRule {
    enum Colour { ORIGINAL,SOLID,RAINBOW }
    String id=UUID.randomUUID().toString(),find="",replacement="",importKey="";
    boolean enabled=true,caseSensitive=false,wholeWord=false,removeText=false;
    Colour colour=Colour.SOLID;
    int rgb=0x69DCEC;
    double speed=0.2;
    WordRule copy(){var r=new WordRule();r.id=id;r.find=find;r.replacement=replacement;r.importKey=importKey;r.enabled=enabled;r.caseSensitive=caseSensitive;r.wholeWord=wholeWord;r.removeText=removeText;r.colour=colour;r.rgb=rgb;r.speed=speed;return r;}
    void sanitize(){
        if(id==null||id.length()>80)id=UUID.randomUUID().toString();
        find=limit(find,256);replacement=limit(replacement,512);importKey=limit(importKey,2048);
        if(colour==null)colour=Colour.ORIGINAL;rgb&=0xFFFFFF;
        speed=Double.isFinite(speed)?Math.clamp(speed,.02,2):.2;
    }
    private static String limit(String s,int max){if(s==null)return "";s=s.replace("\n","").replace("\r","");int end=Math.min(max,s.length());if(end>0&&Character.isHighSurrogate(s.charAt(end-1)))end--;return s.substring(0,end);}
}
