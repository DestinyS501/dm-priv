package dev.dm.mixin;

import dev.dm.spotify.SlayerSpawnMarker;
import dev.dm.spotify.FireVeil;
import dev.dm.spotify.SvenSolver;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Read the incoming cue on the main thread, before particle-rendering filters can hide it. */
@Mixin(value=ClientPacketListener.class,priority=1500)
abstract class SlayerParticleMixin {
    @Inject(method="handleParticleEvent",at=@At("HEAD"),cancellable=true)
    private void dm$particle(ClientboundLevelParticlesPacket p,CallbackInfo ci){SlayerSpawnMarker.particle(p);SvenSolver.particle(p);if(FireVeil.particle(p))ci.cancel();}
    @Inject(method="handleDamageEvent",at=@At("HEAD"))
    private void dm$damage(ClientboundDamageEventPacket p,CallbackInfo ci){SlayerSpawnMarker.damage(p);}
    @Inject(method="handleEntityEvent",at=@At("HEAD"))
    private void dm$death(ClientboundEntityEventPacket p,CallbackInfo ci){SlayerSpawnMarker.entityEvent(p);}
}
