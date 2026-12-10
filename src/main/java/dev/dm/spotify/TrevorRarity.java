package dev.dm.spotify;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import java.util.ArrayList;
import java.util.Optional;
import java.util.regex.Pattern;

/** Exact NPC assignment only; retain both native component and legacy rarity colours. */
final class TrevorRarity {
    private static final Pattern ASSIGNMENT=Pattern.compile(
        "^\\s*\\[NPC\\] Trevor: You can find your ([A-Z][A-Z ]{1,31}) animal near (?:the )?(.+?)\\.\\s*(?:\\(\\d+\\))?\\s*$");
    private static final int[] LEGACY={0x000000,0x0000AA,0x00AA00,0x00AAAA,0xAA0000,0xAA00AA,0xFFAA00,0xAAAAAA,
        0x555555,0x5555FF,0x55FF55,0x55FFFF,0xFF5555,0xFF55FF,0xFFFF55,0xFFFFFF};
    record Result(String text,int color,String location,int locationColor) {
        Component title(){return Component.literal(text).withStyle(s->s.withColor(color).withBold(true));}
        Component subtitle(){return Component.literal(location).withStyle(s->s.withColor(locationColor).withBold(false));}
    }
    static Result parse(Component component){
        if(component==null||!component.getString().contains("You can find your "))return null;
        StringBuilder plain=new StringBuilder();
        var colors=new ArrayList<Integer>();
        component.visit((style,text)->{
            int base=style.getColor()==null?0xFFFFFF:style.getColor().getValue(),color=base;
            for(int i=0;i<text.length();i++){
                char c=text.charAt(i);
                if(c=='§'&&i+1<text.length()){
                    char code=Character.toLowerCase(text.charAt(++i));int value="0123456789abcdef".indexOf(code);
                    if(value>=0)color=LEGACY[value];else if(code=='r')color=base;
                    continue;
                }
                plain.append(c=='\u00a0'?' ':c);colors.add(color);
            }
            return Optional.<Void>empty();
        },Style.EMPTY);
        var match=ASSIGNMENT.matcher(plain);
        if(!match.matches()||match.group(2).isBlank())return null;
        int locationStart=match.start(2);
        while(Character.isWhitespace(plain.charAt(locationStart)))locationStart++;
        return new Result(match.group(1),colors.get(match.start(1)),match.group(2).strip(),colors.get(locationStart));
    }
    static double opacity(long start,long now){
        if(start==0||now<start)return 0;
        double seconds=(now-start)/1e9;
        return seconds<1.7?1:Math.max(0,1-(seconds-1.7)/0.3);
    }
}
