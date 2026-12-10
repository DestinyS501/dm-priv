package dev.dm.spotify;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Edge detection on the player's own Slayer sidebar, without predicting from nearby particles.
 * Also owns the encounter identity: {@link #encounter()} changes only on evidence of a genuinely
 * new boss (quest start, a progress reset after the previous boss finished, a changed quest, or a
 * spawn long after the previous one finished). Finishing a boss never resets duplicate suppression
 * by itself, so late duplicate messages after a fast kill stay duplicates.
 */
final class SlayerSpawnPhase {
    private static final Pattern PROGRESS=Pattern.compile("^\\(?([\\d,.]+[kKmM]?)/([\\d,.]+[kKmM]?)\\)? (?:Combat XP|Kills)$");
    private static final Pattern BOSS=Pattern.compile("^(?:"+java.util.Arrays.stream(SlayerData.Kind.values()).map(kind->Pattern.quote(kind.boss)).collect(java.util.stream.Collectors.joining("|"))+"|Atoned Horror)(?: [IVXLCDM]+| [1-9])?$");
    /** A same-named spawn this long after a finished boss cannot be a duplicate of it. */
    static final long NEW_BOSS_GAP=8_000_000_000L;
    private enum Board { NONE, GRINDING, FULL, FIGHTING, SLAIN }
    private String quest;
    private boolean armed,announced,finished;
    private Board board=Board.NONE;
    private long encounter,spawnAt=Long.MIN_VALUE;
    long encounter(){return encounter;}
    private void begin(){encounter++;armed=announced=finished=false;spawnAt=Long.MIN_VALUE;}
    void clear(){quest=null;board=Board.NONE;begin();}
    void chat(String text){chat(text,Long.MIN_VALUE);}
    void chat(String text,long now){
        for(String line:text.split("\\R")){
            String clean=SlayerData.clean(line);
            if(clean.equals("SLAYER QUEST STARTED!"))begin();
            else if(clean.equals("SLAYER QUEST COMPLETE!")||clean.equals("SLAYER QUEST FAILED!")){armed=false;finished=true;}
            else if(SlayerSpawnCue.parse(line)!=null){
                if(finished&&now!=Long.MIN_VALUE&&spawnAt!=Long.MIN_VALUE&&now-spawnAt>=NEW_BOSS_GAP)begin();
                if(!announced||spawnAt==Long.MIN_VALUE)spawnAt=now;
                armed=false;announced=true;
            }else if(SlayerSpawnCue.isCocoon(line)){armed=false;announced=true;}
        }
    }
    private static double number(String raw){
        char suffix=Character.toLowerCase(raw.charAt(raw.length()-1));
        double factor=suffix=='k'?1000:suffix=='m'?1000000:1;
        String digits=factor==1?raw:raw.substring(0,raw.length()-1);
        try{return Double.parseDouble(digits.replace(",",""))*factor;}catch(NumberFormatException ignored){return Double.NaN;}
    }
    boolean observe(List<String> sidebar){return observe(sidebar,Long.MIN_VALUE);}
    /** True once per encounter, when the personal sidebar shows the boss is due. */
    boolean observe(List<String> sidebar,long now){
        var lines=sidebar.stream().map(SlayerData::clean).toList();
        if(!lines.contains("Slayer Quest"))return false;
        String key=null;
        for(String line:lines)if(BOSS.matcher(line).matches())key=line;
        if(key==null)return false;
        if(!key.equals(quest)){if(quest!=null)begin();quest=key;}
        Board next=Board.NONE;
        if(lines.contains("Boss slain!"))next=Board.SLAIN;
        else if(lines.contains("Slay the boss!"))next=Board.FIGHTING;
        else for(String line:lines){
            var m=PROGRESS.matcher(line);if(!m.matches())continue;
            double current=number(m.group(1)),total=number(m.group(2));
            if(!Double.isFinite(current)||!Double.isFinite(total)||total<=0||current<0)continue;
            next=current<total?Board.GRINDING:Board.FULL;
        }
        if(next==Board.NONE)return false;
        // New progress after the previous boss finished means a new quest, even without (or before) its chat.
        // A stale progress line that merely repeats is not a reset.
        if(next==Board.GRINDING&&(board==Board.SLAIN||finished&&(board==Board.FULL||board==Board.FIGHTING)))begin();
        board=next;
        switch(next){
            case SLAIN->{armed=false;finished=true;return false;} // Finished, but still the same encounter.
            case GRINDING->{if(!announced)armed=true;return false;}
            default->{
                if(armed&&!announced){armed=false;announced=true;spawnAt=now;return true;}
                return false;
            }
        }
    }
}
