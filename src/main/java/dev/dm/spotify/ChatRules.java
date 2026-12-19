package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/** Bounded literal matching, compiled once when settings/name change. No user regex on the render thread. */
final class ChatRules {
    private static final Pattern FORMATTING=Pattern.compile("§.");
    private static final Pattern GLOBAL=Pattern.compile("^(?:\\[[^]\\r\\n]{1,48}\\]\\s*)*[A-Za-z0-9_]{1,16}(?:\\s*[^: \\r\\n]{1,8})?\\s*: .+");
    private static final Pattern PARTY_NOTICE=Pattern.compile("^(?:(?:\\[[^]]+\\]\\s*)?[A-Za-z0-9_]{1,16} (?:joined|left) the party[!.]|You (?:have )?(?:joined|left) .{0,80}party[!.]|The party (?:was|has been) disbanded[!.]|Party Members:? ?\\(?\\d*\\)?|Party (?:Leader|Moderators|Members):.*)$");
    private static final Pattern COUNTED=Pattern.compile("(?s).* (?:\\([2-9]\\d*\\)|\\(1\\d+\\)|\\[[x×]\\d+\\]|[×x]\\d+)$");
    static String plain(String text){return FORMATTING.matcher(text==null?"":text).replaceAll("").replace('\u00a0',' ').trim();}
    static ChatChannel channel(String raw,boolean client,boolean player){
        String text=plain(raw);
        if(text.startsWith("Party > "))return ChatChannel.PARTY;
        if(text.startsWith("Guild > "))return ChatChannel.GUILD;
        if(text.startsWith("Co-op > ")||text.startsWith("Coop > "))return ChatChannel.COOP;
        if(!partner(text).isEmpty())return ChatChannel.PRIVATE;
        if(text.startsWith("[NPC] "))return ChatChannel.SYSTEM;
        if(client)return ChatChannel.SYSTEM;
        if(PARTY_NOTICE.matcher(text).matches())return ChatChannel.PARTY;
        return player||GLOBAL.matcher(text).matches()?ChatChannel.GLOBAL:ChatChannel.SYSTEM;
    }
    static String partner(String text){
        if(!(text.startsWith("From ")||text.startsWith("To ")))return "";
        int colon=text.indexOf(':');if(colon<0||colon>100)return "";
        String header=text.substring(text.indexOf(' ')+1,colon).trim();
        // Remove rank/level labels; a nickname must still be an exact Minecraft username.
        header=header.replaceAll("\\[[^]]*\\]","").trim();
        return header.matches("[A-Za-z0-9_]{1,16}")?header:"";
    }
    static String body(String text,ChatChannel channel){
        if(channel!=ChatChannel.SYSTEM){int colon=text.indexOf(':');if(colon>=0)return text.substring(colon+1).stripLeading();}
        return text;
    }
    static boolean compactable(String text){
        String s=plain(text);
        return !s.isBlank()&&!COUNTED.matcher(s).matches()&&!s.matches("[\\s\\-=_▬─━]{3,}");
    }
    static Pattern matcher(String name,List<String> words,boolean matchCase,boolean wholeWords){
        var all=new LinkedHashSet<String>();
        // Your name matches in any case (people rarely type it exactly); Match case is for keywords.
        if(name!=null&&!name.isBlank())all.add("(?iu:"+Pattern.quote(name)+")");
        for(String word:words)if(word!=null&&!word.isBlank())all.add(Pattern.quote(word.trim()));
        if(all.isEmpty())return null;
        String expression=String.join("|",all);
        if(wholeWords)expression="(?<![\\p{L}\\p{N}_])(?:"+expression+")(?![\\p{L}\\p{N}_])";
        return Pattern.compile(expression,matchCase?0:Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    }
    static boolean mentioned(String text,ChatChannel channel,Pattern matcher){
        if(matcher==null||channel==ChatChannel.PRIVATE&&text.startsWith("To "))return false;
        return matcher.matcher(body(text,channel)).find();
    }
    static String route(String input,ChatChannel target,String partner){
        if(input.isBlank()||input.stripLeading().startsWith("/"))return input;
        return switch(target){
            case PARTY->"/pc "+input;
            case GUILD->"/gc "+input;
            case COOP->"/cc "+input;
            case PRIVATE->partner.matches("[A-Za-z0-9_]{1,16}")?"/msg "+partner+" "+input:null;
            default->input;
        };
    }
}
