package dev.dm.spotify;

import java.util.LinkedHashMap;

/** Multiple trackers may announce the same pickup. Different drops remain independent. */
final class RareDropGate {
    private static final long WINDOW=750_000_000L;
    private final LinkedHashMap<String,Long> seen=new LinkedHashMap<>();
    boolean accept(String item,long now){
        if(item==null||item.isBlank())return false;
        Long previous=seen.get(item);
        if(previous!=null&&now>=previous&&now-previous<WINDOW)return false;
        seen.remove(item);
        if(seen.size()>=32)seen.remove(seen.keySet().iterator().next());
        seen.put(item,now);return true;
    }
    void clear(){seen.clear();}
}
