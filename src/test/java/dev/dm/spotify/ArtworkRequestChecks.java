package dev.dm.spotify;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

final class ArtworkRequestChecks {
    static int run(){
        int n=0;var gate=new ArtworkRequestState();long now=1_000_000_000L;
        if(!gate.begin("A",now)||gate.begin("A",now))throw new AssertionError("Artwork request is deduplicated");n++;
        gate.fail("A",now);
        if(gate.current("A")||gate.begin("A",now+ArtworkRequestState.RETRY-1))throw new AssertionError("Failure releases active request but keeps retry cooldown");n++;
        if(!gate.begin("A",now+ArtworkRequestState.RETRY))throw new AssertionError("Same artwork retries at60s after either failure path");n++;
        gate.begin("B",now+ArtworkRequestState.RETRY);gate.fail("A",now+ArtworkRequestState.RETRY+1);
        if(!gate.current("B"))throw new AssertionError("Stale failure must not cancel the newer cover");n++;
        gate.fail("B",now+ArtworkRequestState.RETRY+2);
        if(!gate.begin("B",now+2*ArtworkRequestState.RETRY+2))throw new AssertionError("Repeated upload failures can recover");n++;
        gate.stop();if(gate.current("B")||gate.begin("C",Long.MAX_VALUE))throw new AssertionError("Shutdown rejects stale work");n++;
        try(var in=ArtworkRequestChecks.class.getResourceAsStream("SpotifyArtwork.class")){
            var type=new ClassNode();new ClassReader(in).accept(type,0);int fail=0;
            for(var m:type.methods)for(var ins:m.instructions)if(ins instanceof MethodInsnNode call&&call.owner.equals("dev/dm/spotify/ArtworkRequestState")&&call.name.equals("fail"))fail++;
            if(fail<3)throw new AssertionError("Queue rejection, download and client upload failures must use the same retry gate");n++;
        }catch(java.io.IOException e){throw new AssertionError(e);}
        return n;
    }
}
