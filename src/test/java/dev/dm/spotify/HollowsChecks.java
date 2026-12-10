package dev.dm.spotify;

import net.minecraft.world.phys.Vec3;
import java.util.*;

final class HollowsChecks {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Hollows check "+checks);}
    static int run(){
        checks=0;
        for(var kind:HollowsLandmark.values())check(HollowsLandmark.area("§d⏣ "+kind.title)==kind);
        check(HollowsLandmark.area("Khazad-dum")==HollowsLandmark.BAL);
        check(HollowsLandmark.area("Goblin Queen’s Den")==HollowsLandmark.QUEEN);
        check(HollowsLandmark.area("Jungle")==null);
        check(HollowsLandmark.area("Slayer Quest")==null);
        check(HollowsLandmark.npc("§eKing Yolkar")==HollowsLandmark.KING);
        check(HollowsLandmark.npc("Kalhuiki Door Guardian")==HollowsLandmark.TEMPLE);
        check(HollowsLandmark.npc("Professor Robot")==HollowsLandmark.CITY);
        check(HollowsLandmark.npc("Keeper of Diamond")==HollowsLandmark.DIVAN);
        check(HollowsLandmark.npc("§c[Lv200] Boss Corleone §a1,000,000/1,000,000❤")==HollowsLandmark.CORLEONE);
        check(HollowsLandmark.npc("☠ [Lv200] Boss Corleone 1M❤")==HollowsLandmark.CORLEONE);
        check(HollowsLandmark.npc("[Lv100] Bal 200❤")==HollowsLandmark.BAL);
        check(HollowsLandmark.npc("Team Treasurite")==null);
        check(HollowsLandmark.npc("King YolkarFan")==null);
        check(HollowsLandmark.npc("Boss CorleoneFan")==null);
        check(HollowsLandmark.npc("[MVP+] Corleone")==null);
        check(HollowsLandmark.server(List.of("11/27/26 m18C0U","Mines of Divan")).equals("m18c0u"));
        check(HollowsLandmark.server(List.of("Magma Fields","mini123Ab")).equals("mini123ab"));
        check(HollowsLandmark.server(List.of("Mines of Divan")).isEmpty());
        // Dragon's Lair, dialogue and regions.
        check(HollowsLandmark.area("⏣ Dragon's Lair")==HollowsLandmark.DRAGON);
        check(HollowsLandmark.npc("Golden Dragon")==HollowsLandmark.DRAGON);
        check(HollowsLandmark.dialogue("§e[NPC] §bKing Yolkar§f: Hello traveller")==HollowsLandmark.KING);
        check(HollowsLandmark.dialogue("[NPC] Golden Dragon: ...")==HollowsLandmark.DRAGON);
        check(HollowsLandmark.dialogue("[NPC] Keeper of Lapis: Bring me")==HollowsLandmark.DIVAN);
        check(HollowsLandmark.dialogue("[NPC] Professor Robot: beep")==HollowsLandmark.CITY);
        check(HollowsLandmark.dialogue("[NPC] Kalhuiki Door Guardian: halt")==HollowsLandmark.TEMPLE);
        check(HollowsLandmark.dialogue("Party > Player: [NPC] King Yolkar: fake")==null); // Relayed text cannot record contact.
        check(HollowsLandmark.dialogue("[NoPo] [NPC] King Yolkar: fake")==null);
        check(HollowsLandmark.dialogue("[NPC] Odawa: hi")==null);
        check(HollowsLandmark.dialogue("King Yolkar: no prefix")==null);
        check("Mithril Deposits".equals(HollowsLandmark.region("§a⏣ Mithril Deposits")));
        check("Jungle".equals(HollowsLandmark.region("⏣ Jungle"))&&HollowsLandmark.region("Jungle Temple")==null);
        check(HollowsLandmark.region("Crystal Nucleus")==null);
        for(String region:HollowsLandmark.REGIONS)check(HollowsLandmark.area(region)==null); // Regions never become point landmarks.

        var memory=new HollowsMemory();Object world=new Object();
        check(memory.session(world,"mini1"));
        var p=new Vec3(300,80,650);
        check(memory.observe(HollowsLandmark.DIVAN,p,HollowsMemory.Evidence.AREA));
        check(!memory.observe(HollowsLandmark.DIVAN,p.add(2,0,0),HollowsMemory.Evidence.AREA));
        check(memory.observe(HollowsLandmark.DIVAN,p.add(5,0,0),HollowsMemory.Evidence.NPC));
        check(!memory.observe(HollowsLandmark.DIVAN,p,HollowsMemory.Evidence.AREA));
        check(!memory.observe(HollowsLandmark.DIVAN,null,HollowsMemory.Evidence.HEARD)); // Dialogue never adds a duplicate.
        check(memory.markers().size()==1&&memory.markers().getFirst().position().equals(p.add(5,0,0)));
        check(!memory.session(world,"")&&memory.markers().size()==1);
        check(!memory.session(world,"mini1"));
        // Heard but not seen: recorded without coordinates, then upgraded by an in-person sighting.
        check(memory.observe(HollowsLandmark.DRAGON,null,HollowsMemory.Evidence.HEARD));
        check(!memory.observe(HollowsLandmark.DRAGON,null,HollowsMemory.Evidence.HEARD));
        check(memory.markers().stream().anyMatch(m->m.kind()==HollowsLandmark.DRAGON&&!m.located()));
        check(!memory.observe(HollowsLandmark.DRAGON,p,HollowsMemory.Evidence.HEARD)); // HEARD can never carry a position.
        check(!memory.observe(HollowsLandmark.KING,null,HollowsMemory.Evidence.NPC)); // Located evidence needs a position.
        var lair=new Vec3(600,120,400);
        check(memory.observe(HollowsLandmark.DRAGON,lair,HollowsMemory.Evidence.NPC));
        check(memory.markers().stream().filter(m->m.kind()==HollowsLandmark.DRAGON).count()==1);
        check(memory.markers().stream().anyMatch(m->m.kind()==HollowsLandmark.DRAGON&&lair.equals(m.position())));
        // Multiple Grottos stay separate only when their visited points are far apart.
        check(memory.observe(HollowsLandmark.GROTTO,new Vec3(350,90,320),HollowsMemory.Evidence.AREA));
        check(!memory.observe(HollowsLandmark.GROTTO,new Vec3(354,90,320),HollowsMemory.Evidence.AREA));
        check(memory.observe(HollowsLandmark.GROTTO,new Vec3(700,90,320),HollowsMemory.Evidence.AREA));
        check(memory.markers().stream().filter(m->m.kind()==HollowsLandmark.GROTTO).map(HollowsMemory.Marker::number).toList().equals(List.of(1,2)));
        check(!memory.observe(HollowsLandmark.TEMPLE,new Vec3(0,90,0),HollowsMemory.Evidence.NPC));
        check(!memory.observe(HollowsLandmark.TEMPLE,new Vec3(Double.NaN,90,300),HollowsMemory.Evidence.NPC));
        check(memory.region("Mithril Deposits")&&!memory.region("Mithril Deposits")&&!memory.region("Spider's Den")&&!memory.region(null));
        check(memory.regions().equals(List.of("Mithril Deposits")));
        check(memory.session(world,"mini2")&&memory.markers().isEmpty()&&memory.regions().isEmpty());
        memory.observe(HollowsLandmark.KING,p,HollowsMemory.Evidence.NPC);
        check(memory.session(new Object(),"mini2")&&memory.markers().isEmpty());
        sightings();
        return checks;
    }
    private static final class Probe implements HollowsSightings.Probe {
        final Map<Integer,Vec3> at=new HashMap<>();final Set<Integer> clear=new HashSet<>();int lines;
        public Vec3 position(int id){return at.get(id);}
        public double distanceSquared(Vec3 p){return p.distanceToSqr(Vec3.ZERO);}
        public boolean visible(int id){lines++;return clear.contains(id);}
    }
    private static void sightings(){
        // Camera view: looking along +Z, up +Y, left +X, 70 degree vertical FOV, 16:9 window.
        Vec3 eye=new Vec3(0,64,0),fwd=new Vec3(0,0,1),up=new Vec3(0,1,0),left=new Vec3(1,0,0);double fov=70,aspect=16/9.0;
        check(HollowsSightings.inView(eye,fwd,up,left,new Vec3(0,64,20),fov,aspect)); // Straight ahead.
        check(HollowsSightings.inView(eye,fwd,up,left,new Vec3(20,64,20),fov,aspect)); // 45 degrees left: inside the wide horizontal view.
        check(!HollowsSightings.inView(eye,fwd,up,left,new Vec3(0,64,-20),fov,aspect)); // Behind the camera.
        check(!HollowsSightings.inView(eye,fwd,up,left,new Vec3(0,64,0.01),fov,aspect)); // At the camera.
        check(!HollowsSightings.inView(eye,fwd,up,left,new Vec3(-40,64,10),fov,aspect)); // Far to the right, off screen.
        check(!HollowsSightings.inView(eye,fwd,up,left,new Vec3(0,84,20),fov,aspect)); // 45 degrees up: above a 70 degree view.
        check(HollowsSightings.inView(eye,fwd,up,left,new Vec3(0,74,20),fov,aspect)); // 27 degrees up: inside.
        check(!HollowsSightings.inView(eye,fwd,up,left,new Vec3(30,64,20),fov,1.0)); // Square window narrows the horizontal view.
        var s=new HollowsSightings();var probe=new Probe();var seen=new ArrayList<HollowsLandmark>();
        check(!s.offer(1,null)&&s.size()==0);
        probe.at.put(1,new Vec3(10,0,0));probe.at.put(2,new Vec3(100,0,0));probe.at.put(3,new Vec3(20,0,0));
        s.offer(1,HollowsLandmark.KING);s.offer(2,HollowsLandmark.CORLEONE);s.offer(3,HollowsLandmark.CITY);
        // Out of name-tag range: never checked, never recorded.
        // In range but behind terrain: checked, not recorded, retried later.
        check(s.step(8,probe,(k,p)->seen.add(k))==2&&seen.isEmpty()&&s.size()==3&&probe.lines==2);
        probe.clear.add(3);
        check(s.step(8,probe,(k,p)->seen.add(k))==2&&seen.equals(List.of(HollowsLandmark.CITY))&&s.size()==2);
        // Budget bounds the sight lines per call, and hidden NPCs rotate behind others.
        for(int id=10;id<40;id++){probe.at.put(id,new Vec3(5,0,0));s.offer(id,HollowsLandmark.KING);}
        check(s.size()==HollowsSightings.CAPACITY&&!s.offer(99,HollowsLandmark.KING));
        probe.lines=0;check(s.step(4,probe,(k,p)->{})==4&&probe.lines==4);
        probe.at.remove(1);s.step(64,probe,(k,p)->{});check(s.size()==HollowsSightings.CAPACITY-1); // Unloaded entity dropped.
        s.offer(2,null);check(s.size()==HollowsSightings.CAPACITY-2); // Renamed away from a landmark.
        s.clear();check(s.size()==0);
    }
}
