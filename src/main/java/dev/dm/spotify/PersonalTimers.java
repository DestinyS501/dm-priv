package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/** At most six active real-time reminders. Expired/cancelled reminders leave no history. */
final class PersonalTimers {
    private static final Pattern PART=Pattern.compile("(\\d+)([dhms])",Pattern.CASE_INSENSITIVE);
    record Timer(long id,String label,long deadline) {}
    private final List<Timer> active=new ArrayList<>();
    private long nextId;
    static long parse(String input){
        String text=Objects.requireNonNullElse(input, "").trim().toLowerCase(Locale.ROOT);
        if(text.matches("\\d+"))text+="s";
        var matcher=PART.matcher(text);long seconds=0;int end=0;
        try{
            while(matcher.find()){
                if(matcher.start()!=end)throw new IllegalArgumentException("Use 30s, 5m or 1h30m (maximum 24h).");
                long unit=switch(matcher.group(2)){case "d"->86400;case "h"->3600;case "m"->60;default->1;};
                seconds=Math.addExact(seconds,Math.multiplyExact(Long.parseLong(matcher.group(1)),unit));end=matcher.end();
            }
        }catch(ArithmeticException|NumberFormatException e){throw new IllegalArgumentException("Use a duration from 1 second to 24 hours.");}
        if(end!=text.length()||seconds<=0||seconds>86400)throw new IllegalArgumentException("Use 30s, 5m or 1h30m (maximum 24h).");
        return seconds*1_000_000_000L;
    }
    Timer add(String duration,String label,long now){
        if(active.size()>=6)throw new IllegalArgumentException("Six reminders are already active. Cancel one first.");
        long delay=parse(duration);String name=ChatLogic.toolLabel(label,48);
        var timer=new Timer(++nextId,name.isBlank()?"Reminder":name,now+delay);active.add(timer);return timer;
    }
    List<Timer> active(){return List.copyOf(active);}
    boolean cancel(long id){return active.removeIf(t->t.id==id);}
    List<Timer> expired(long now){
        if(active.isEmpty())return List.of();
        List<Timer> result=null;
        for(int i=0;i<active.size();){var timer=active.get(i);if(now-timer.deadline>=0){if(result==null)result=new ArrayList<>();result.add(timer);active.remove(i);}else i++;}
        return result==null?List.of():List.copyOf(result);
    }
    static String remaining(Timer timer,long now){
        long nanos=timer.deadline-now,seconds=nanos<=0?0:(nanos+999_999_999L)/1_000_000_000L;
        return seconds>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60):String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
    }
}
