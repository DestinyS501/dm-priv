package dev.dm.mixin;

import dev.dm.spotify.DragonTracker;
import dev.dm.spotify.RogueReminder;
import dev.dm.spotify.RagnarokHud;
import dev.dm.spotify.FireVeil;
import dev.dm.spotify.FishingHelper;
import dev.dm.spotify.SlayerHud;
import dev.dm.spotify.SlayerSpawnTitle;
import dev.dm.spotify.SlayerSpawnMarker;
import dev.dm.spotify.SlayerContext;
import dev.dm.spotify.SpotifyMod;
import dev.dm.spotify.CorpseEsp;
import dev.dm.spotify.HollowsStructures;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class DragonPacketMixin {
    // This invocation is after vanilla's main-thread handoff, before chat mods can hide/rewrite it.
    // Overlay packets take the other branch and cannot trigger a party reply.
    @Inject(method="handleSystemChat",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/chat/ChatListener;handleSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void dm$spotifyParty(ClientboundSystemChatPacket p,CallbackInfo ci){SpotifyMod.systemMessage(p.content());}
    @Inject(method="handleMoveEntity",at=@At("TAIL"))
    private void dm$traffic(ClientboundMoveEntityPacket p,CallbackInfo ci){RogueReminder.traffic();}
    @Inject(method="handleSetTime",at=@At("TAIL"))
    private void dm$clock(ClientboundSetTimePacket p,CallbackInfo ci){RogueReminder.time(p.gameTime());dev.dm.spotify.WispLantern.time(p.gameTime());dev.dm.spotify.EmanSkip.time(p.gameTime());}
    @Inject(method="setActionBarText",at=@At("TAIL"))
    private void dm$abilityBar(ClientboundSetActionBarTextPacket p,CallbackInfo ci){RogueReminder.message(p.text().getString(),true);RagnarokHud.message(p.text().getString(),true);dev.dm.spotify.EmanSkip.message(p.text().getString(),true);dev.dm.spotify.KatanaAbility.message(p.text().getString(),true);FireVeil.message(p.text().getString(),true);FishingHelper.message(p.text().getString(),true);}
    @Inject(method="handleSystemChat",at=@At("TAIL"))
    private void dm$abilityChat(ClientboundSystemChatPacket p,CallbackInfo ci){
        RogueReminder.message(p.content().getString(),p.overlay());
        RagnarokHud.message(p.content().getString(),p.overlay());
        dev.dm.spotify.EmanSkip.message(p.content().getString(),p.overlay());
        dev.dm.spotify.KatanaAbility.message(p.content().getString(),p.overlay());
        FireVeil.message(p.content().getString(),p.overlay());
        FishingHelper.message(p.content().getString(),p.overlay());
        if(!p.overlay()){String text=p.content().getString();SlayerHud.observe(text);HollowsStructures.chat(text);}
    }
    @Inject(method="handleSetPlayerTeamPacket",at=@At("TAIL"))
    private void dm$slayerTeam(ClientboundSetPlayerTeamPacket p,CallbackInfo ci){SlayerContext.changed();SlayerSpawnTitle.scoreboard();SlayerSpawnMarker.scoreboard();}
    @Inject(method="handleSetScore",at=@At("TAIL"))
    private void dm$slayerScore(ClientboundSetScorePacket p,CallbackInfo ci){SlayerContext.changed();SlayerSpawnTitle.scoreboard();SlayerSpawnMarker.scoreboard();}
    @Inject(method="handleSetDisplayObjective",at=@At("TAIL"))
    private void dm$slayerSidebar(ClientboundSetDisplayObjectivePacket p,CallbackInfo ci){SlayerContext.changed();SlayerSpawnTitle.scoreboard();SlayerSpawnMarker.scoreboard();}
    // TAIL runs after vanilla's main-thread handoff, avoiding double observations.
    @Inject(method="handleRemoveEntities",at=@At("TAIL"))
    private void dm$removed(ClientboundRemoveEntitiesPacket packet,CallbackInfo ci) { DragonTracker.removed(packet); }
    @Inject(method="handleAddEntity",at=@At("TAIL"))
    private void dm$spawn(ClientboundAddEntityPacket packet,CallbackInfo ci) { DragonTracker.spawn(packet); }
    @Inject(method="handleSoundEvent",at=@At("TAIL"))
    private void dm$sound(ClientboundSoundPacket packet,CallbackInfo ci) { DragonTracker.sound(packet);dev.dm.spotify.EmanSkip.sound(packet); }
    @Inject(method="handleSetEntityData",at=@At("TAIL"))
    private void dm$data(ClientboundSetEntityDataPacket packet,CallbackInfo ci) { DragonTracker.metadata(packet);SlayerSpawnMarker.metadata(packet);HollowsStructures.metadata(packet.id()); dev.dm.spotify.SvenSolver.metadata(packet.id());FishingHelper.metadata(packet.id());dev.dm.spotify.WispLantern.metadata(packet.id());dev.dm.spotify.EmanSkip.metadata(packet.id()); }
    @Inject(method="handleSetEquipment",at=@At("TAIL"))
    private void dm$corpseEquipment(ClientboundSetEquipmentPacket packet,CallbackInfo ci) { CorpseEsp.equipment(packet); }
}
