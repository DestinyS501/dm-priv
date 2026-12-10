package dev.dm.spotify;

import java.util.*;
import java.util.function.*;

/** One job per loaded chunk identity. Completed jobs stay known until unload; no repeated polling. */
final class HollowsScanQueue {
    static final int CAPACITY=2048,READ_BUDGET=2048,JOB_BUDGET=8;
    static final long TIME_BUDGET=350_000L;
    private static final class Entry {
        final long key;final Object identity;
        Supplier<HollowsScanner> factory;HollowsScanner scanner;
        Entry(long key,Object identity,Supplier<HollowsScanner> factory){this.key=key;this.identity=identity;this.factory=factory;}
        HollowsScanner scanner(){if(scanner==null){scanner=factory.get();factory=null;}return scanner;}
    }
    private final Map<Long,Entry> known=new HashMap<>();
    private final ArrayDeque<Entry> pending=new ArrayDeque<>();
    private long reads,slices,totalNanos,maxNanos;
    boolean offer(long key,Object identity,Supplier<HollowsScanner> factory){
        var old=known.get(key);
        if(old!=null&&old.identity==identity)return false;
        if(old!=null)remove(key);
        if(known.size()>=CAPACITY)return false;
        var entry=new Entry(key,identity,factory);known.put(key,entry);pending.addLast(entry);return true;
    }
    void remove(long key){var entry=known.remove(key);if(entry!=null)pending.remove(entry);}
    void clear(){known.clear();pending.clear();reads=slices=totalNanos=maxNanos=0;}
    void step(Consumer<HollowsScanner.Find> found){step(System::nanoTime,found);}
    void step(LongSupplier clock,Consumer<HollowsScanner.Find> found){
        if(pending.isEmpty())return;
        long start=clock.getAsLong(),deadline=start+TIME_BUDGET;
        int budget=READ_BUDGET,jobs=0;
        while(!pending.isEmpty()&&budget>0&&jobs++<JOB_BUDGET&&clock.getAsLong()<deadline){
            var entry=pending.peekFirst();
            var scanner=entry.scanner();
            int used=scanner.step(budget,deadline,clock,found);budget-=used;reads+=used;
            if(scanner.done()){pending.removeFirst();entry.scanner=null;}else break;
        }
        long elapsed=clock.getAsLong()-start;slices++;totalNanos+=elapsed;maxNanos=Math.max(maxNanos,elapsed);
    }
    int pending(){return pending.size();}
    int completed(){return known.size()-pending.size();}
    long reads(){return reads;}
    long slices(){return slices;}
    long totalNanos(){return totalNanos;}
    long maxNanos(){return maxNanos;}
}
