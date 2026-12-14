package dev.dm.spotify;

import java.util.*;

/** Persistent, profile-separated milestone latches. Re-reading or changing screens cannot re-arm one. */
final class RngMilestoneState {
    static final double LOW=.699,HIGH=.701,CROSS_LIMIT=.705;
    static final class Entry {
        String item="",name="";long value=-1,goal=-1;
        boolean estimated;
        Set<String> alerted=new HashSet<>();
    }
    final Map<String,Entry> entries=new LinkedHashMap<>();
    final Map<String,String> aliases=new HashMap<>();
    void alias(String from,String to){
        if(from.equals(to))return;
        aliases.put(from,to);
        for(String key:new ArrayList<>(entries.keySet()))if(key.startsWith(from+"|")){
            var source=entries.remove(key);var target=entries.putIfAbsent(to+key.substring(from.length()),source);
            if(target!=null&&source.alerted!=null){if(target.alerted==null)target.alerted=new HashSet<>();target.alerted.addAll(source.alerted);}
        }
    }
    static String itemKey(String name){return RngMeterReading.normalized(name);}
    Entry entry(String scope,String meter){return entries.computeIfAbsent(scope+"|"+meter,k->new Entry());}
    boolean update(String scope,RngMeterReading r,boolean mayAlert){
        if(scope==null||scope.isBlank()||r==null||r.value()<0)return false;
        var e=entry(scope,r.meter());
        if(e.alerted==null)e.alerted=new HashSet<>();
        long previous=e.value;String previousItem=e.item;
        // Small corrections near the boundary must never turn into another cycle.
        if(previous>=0&&r.value()<previous&&r.goal()>0&&r.value()<r.goal()*.60)e.alerted.clear();
        e.item=itemKey(r.name());e.name=r.name();e.value=r.value();e.goal=r.goal();e.estimated=r.estimated();
        if(e.item.isEmpty()||e.goal<=0)return false;
        double ratio=e.value/(double)e.goal;
        boolean near=ratio>=LOW-1e-10&&ratio<=HIGH+1e-10;
        boolean crossed=previousItem.equals(e.item)&&previous>=0&&previous/(double)e.goal<.70&&ratio>=.70&&ratio<=CROSS_LIMIT+1e-10;
        if(!mayAlert||e.alerted.contains(e.item)||!near&&!crossed)return false;
        e.alerted.add(e.item);return true;
    }
    void reset(String scope,String meter){var e=entry(scope,meter);e.value=0;e.estimated=false;if(e.alerted==null)e.alerted=new HashSet<>();else e.alerted.clear();}
    static long runGain(int score,String rank){return rank.equals("S+")&&score>=300&&score<=317?score:rank.equals("S")&&score>=270&&score<300?(long)Math.floor(score*.7):0;}
}
