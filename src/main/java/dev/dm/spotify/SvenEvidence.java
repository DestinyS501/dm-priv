/* SPDX-License-Identifier: LGPL-3.0-only
 * Adapted from Siroz555/CaribouStonks SvenBossFeature and AlphaChief,
 * commit 1bb30d19c096c302ec8bb5b83d599d497c78079c. DM adaptation, 2026.
 */
package dev.dm.spotify;

import java.util.*;

/** Four bounded candidates; no world access, rendering, or automatic player actions. */
final class SvenEvidence {
    enum Chief {
        WARRIOR("Warrior Wolf"), RANGER("Ranger Wolf"), HOWLING("Howling Wolf"), EXPLOSIVE("Explosive Wolf");
        final String name;
        Chief(String name){this.name=name;}
        static Chief parse(String name){for(var c:values())if(name.contains(c.name))return c;return null;}
    }
    record Sample(int id,double x,double y,double z,boolean stunned) {}
    private final Map<Integer,Double> evidence=new LinkedHashMap<>();
    private List<Sample> samples=List.of();
    private boolean possessing;
    private Integer possessed;
    void clear(){evidence.clear();samples=List.of();possessed=null;possessing=false;}
    void tick(boolean hidden,List<Sample> next,double anchorX,double anchorZ){
        if(hidden!=possessing){possessing=hidden;possessed=null;}
        samples=List.copyOf(next);
        evidence.keySet().removeIf(id->samples.stream().noneMatch(s->s.id==id&&!s.stunned));
        for(var s:samples)if(!s.stunned)evidence.compute(s.id,(id,score)->hidden?(score==null?0:score*.9):0);
        if(!hidden)return;
        Sample closest=null;double distance=2.25;
        for(var s:samples){double dx=s.x-anchorX,dz=s.z-anchorZ,d=dx*dx+dz*dz;if(!s.stunned&&d<=distance){closest=s;distance=d;}}
        if(closest!=null)evidence.merge(closest.id,1.5,Double::sum);
        if(possessed!=null&&!evidence.containsKey(possessed))possessed=null;
        Integer best=null;double score=3;
        for(var e:evidence.entrySet())if(e.getValue()>score){best=e.getKey();score=e.getValue();}
        if(best!=null&&(possessed==null||score>=evidence.get(possessed)+2))possessed=best;
    }
    void soul(int count,double x,double y,double z){
        if(!possessing||count!=2)return;
        Sample closest=null;double distance=4;
        for(var s:samples){double dx=s.x-x,dy=s.y+.5-y,dz=s.z-z,d=dx*dx+dy*dy+dz*dz;if(!s.stunned&&d<=distance){closest=s;distance=d;}}
        if(closest!=null)evidence.merge(closest.id,4.,Double::sum);
    }
    Integer target(){return possessing?possessed:null;}
    double score(int id){return evidence.getOrDefault(id,0.);}
}
