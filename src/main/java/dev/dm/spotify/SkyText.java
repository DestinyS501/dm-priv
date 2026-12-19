package dev.dm.spotify;

import java.util.Locale;
import java.util.regex.Pattern;

/** Small text helpers shared by the profit trackers and item value. Pure functions, unit-tested. */
final class SkyText {
    private SkyText(){}
    static final String[] TIERS={"COMMON","UNCOMMON","RARE","EPIC","LEGENDARY","MYTHIC","DIVINE","SPECIAL","VERY_SPECIAL","ULTIMATE","ADMIN"};
    private static final Pattern CODES=Pattern.compile("§.");
    private static final Pattern FRONT=Pattern.compile("^\\+?([\\d.,]+[kKmM]?)x? (.+)$");
    private static final Pattern BEHIND=Pattern.compile("^(.+?) x([\\d,]+)$");
    record Amount(String name,long amount) {}

    static String clean(String text){return text==null?"":CODES.matcher(text).replaceAll("").replace(' ',' ');}

    /** "Glacite Jewel x2", "8x Enchanted Pork", "+3,000 Glacite Powder" → name and amount (default 1). */
    static Amount amount(String raw){
        String s=clean(raw).trim();
        var behind=BEHIND.matcher(s);if(behind.matches())return new Amount(behind.group(1).trim(),parse(behind.group(2)));
        var front=FRONT.matcher(s);if(front.matches()){long n=parse(front.group(1));if(n>0)return new Amount(front.group(2).trim(),n);}
        return new Amount(s,1);
    }
    /** "1,234" "1.5k" "2m" → whole number; -1 when unreadable. */
    static long parse(String text){
        try{
            String s=text.replace(",","").trim().toLowerCase(Locale.ROOT);double mult=1;
            if(s.endsWith("k")){mult=1e3;s=s.substring(0,s.length()-1);}else if(s.endsWith("m")){mult=1e6;s=s.substring(0,s.length()-1);}else if(s.endsWith("b")){mult=1e9;s=s.substring(0,s.length()-1);}
            return Math.round(Double.parseDouble(s)*mult);
        }catch(RuntimeException e){return -1;}
    }
    static int roman(String s){
        int total=0,prev=0;
        for(int i=s.length()-1;i>=0;i--){
            int v=switch(Character.toUpperCase(s.charAt(i))){case 'I'->1;case 'V'->5;case 'X'->10;case 'L'->50;case 'C'->100;default->0;};
            if(v==0)return -1;
            total+=v<prev?-v:v;prev=Math.max(prev,v);
        }
        return total;
    }
    static String toRoman(int n){
        if(n<=0||n>399)return String.valueOf(n);
        int[] v={100,90,50,40,10,9,5,4,1};String[] r={"C","XC","L","XL","X","IX","V","IV","I"};
        var out=new StringBuilder();for(int i=0;i<v.length;i++)while(n>=v[i]){out.append(r[i]);n-=v[i];}
        return out.toString();
    }
    static String title(String id){
        var out=new StringBuilder();
        for(String w:id.toLowerCase(Locale.ROOT).split("_")){if(w.isEmpty())continue;if(out.length()>0)out.append(' ');out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));}
        return out.toString();
    }
    static String tierColor(String tier){
        return switch(tier==null?"":tier){
            case "UNCOMMON"->"§a";case "RARE"->"§9";case "EPIC"->"§5";case "LEGENDARY"->"§6";case "MYTHIC"->"§d";
            case "DIVINE"->"§b";case "SPECIAL","VERY_SPECIAL"->"§c";case "ULTIMATE"->"§4";case "ADMIN"->"§4";default->"§f";
        };
    }
    /** SkyHanni-style short coins: 999, 1.2k, 12.3M, 1.05B. */
    static String coins(double value){
        double a=Math.abs(value);String sign=value<0?"-":"";
        if(a<1_000)return sign+Math.round(a);
        if(a<1_000_000)return sign+trim(a/1_000)+"k";
        if(a<1_000_000_000)return sign+trim(a/1_000_000)+"M";
        return sign+trim(a/1_000_000_000)+"B";
    }
    private static String trim(double v){
        String s=v>=100?String.format(Locale.ROOT,"%.0f",v):v>=10?String.format(Locale.ROOT,"%.1f",v):String.format(Locale.ROOT,"%.2f",v);
        if(s.contains(".")){s=s.replaceAll("0+$","");if(s.endsWith("."))s=s.substring(0,s.length()-1);}
        return s;
    }
    static String grouped(long n){return String.format(Locale.ROOT,"%,d",n);}
    static String duration(long ms){
        long s=Math.max(0,ms/1000),h=s/3600,m=s/60%60,sec=s%60;
        if(h>0)return h+"h "+m+"m";if(m>0)return m+"m "+sec+"s";return sec+"s";
    }
}
