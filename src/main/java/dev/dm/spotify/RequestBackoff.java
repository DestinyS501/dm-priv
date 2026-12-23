package dev.dm.spotify;

import java.util.LinkedHashMap;

/** Bounded per-key retry deadlines. No work is scheduled until a consumer asks again. */
final class RequestBackoff {
    private record Failure(int count,long until,boolean announced) {}
    private final LinkedHashMap<String,Failure> failures=new LinkedHashMap<>();
    private long revision,nextCheck=Long.MAX_VALUE;
    synchronized boolean ready(String key,long now){var f=failures.get(key);return f==null||now>=f.until();}
    synchronized void failed(String key,long now){
        var old=failures.get(key);int count=old==null?1:Math.min(5,old.count()+1);
        long until=now+Math.min(600_000L,30_000L<<(count-1));
        failures.remove(key);failures.put(key,new Failure(count,until,false));nextCheck=Math.min(nextCheck,until);
        if(failures.size()>2048)failures.remove(failures.keySet().iterator().next());
    }
    /** Invalidate a cached loading result once its retry becomes due, only on consumer demand. */
    synchronized long revision(long now){
        if(now>=nextCheck){
            nextCheck=Long.MAX_VALUE;boolean due=false;
            for(var e:failures.entrySet()){
                var f=e.getValue();if(f.announced())continue;
                if(now>=f.until()){e.setValue(new Failure(f.count(),f.until(),true));due=true;}
                else nextCheck=Math.min(nextCheck,f.until());
            }
            if(due)revision++;
        }
        return revision;
    }
    synchronized void succeeded(String key){failures.remove(key);}
}
