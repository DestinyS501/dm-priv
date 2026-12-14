package dev.dm.spotify;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.ChatFormatting;
import java.net.URI;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SpotifyMod implements ClientModInitializer {
    private static SpotifyMod active;
    private SpotifyService spotify;
    private final AtomicBoolean pending = new AtomicBoolean();
    private final AtomicBoolean skipPending = new AtomicBoolean();
    private long lastPartyRequest;
    private boolean legacyPartySharing;
    private final PartyReplyQueue partyReplies=new PartyReplyQueue();

    @Override public void onInitializeClient() {
        TitleFonts.initialize();
        ModulePreferences.initialize();
        ScaleMe.initialize();
        CommandBindings.initialize();
        ChatTools.initialize();
        SlayerContext.initialize();
        RngMilestoneAlerts.initialize();
        DarkEnd.initialize();
        DragonTracker.initialize();
        RogueReminder.initialize();
        RagnarokHud.initialize();
        WispLantern.initialize();
        FireVeil.initialize();
        RareSeaPulse.initialize();
        FishingHelper.initialize();
        SlayerHud.initialize();
        SlayerSpawnTitle.initialize();
        SlayerVisuals.initialize();
        SvenSolver.initialize();
        EmanSkip.initialize();
        EmanLasers.initialize();
        KatanaAbility.initialize();
        SlayerSpawnMarker.initialize();
        SlayerGoalTools.initialize();
        GeneralTools.initialize();
        ChatEmoji.initialize();
        ChatGifs.initialize();
        InventoryHud.initialize();
        TrevorTitle.initialize();
        CorpseEsp.initialize();
        HollowsStructures.initialize();
        DmHome.initialize();
        spotify = new SpotifyService(FabricLoader.getInstance().getConfigDir().resolve("spotify-dm.json"), this::local);
        legacyPartySharing=spotify.linked();
        active=this;
        SpotifyHud.initialize(spotify);
        SpotifyKeys.initialize();
        ClientSendMessageEvents.CHAT.register(message->partyReplies.activity(System.nanoTime()));
        ClientSendMessageEvents.COMMAND.register(command->partyReplies.activity(System.nanoTime()));
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(!partyReplies.waiting())return;
            var connection=mc.getConnection();
            String command=partyReplies.take(connection,partySharing()&&onHypixel(),System.nanoTime());
            if(command!=null&&connection!=null)connection.sendCommand(command);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {active=null;spotify.close();});
    }

    /** Account actions are available through the DM menu; /currentsong remains a shortcut. */
    static void menuLink(){DmStudio.show(SpotifyConnectionScreen::page);}
    static String savedClientId(){var mod=active;return mod==null?"":mod.spotify.savedClientId();}
    static void menuLink(String clientId){
        var mod=active;
        if(mod==null)return;
        // A new link should not be mistaken for a previously linked account on the next launch.
        if(!ModulePreferences.saveDefault(ModulePreferences.Feature.SPOTIFY_HUD,SpotifyHud.enabled())
            ||!ModulePreferences.saveDefault(ModulePreferences.Feature.SPOTIFY_PARTY,partySharing()))return;
        mod.spotify.run(()->mod.spotify.link(clientId,mod::loginLink));
    }
    static void menuStatus(){var mod=active;if(mod!=null)mod.spotify.run(mod.spotify::status);}
    static void menuUnlink(){var mod=active;if(mod!=null)mod.spotify.run(mod.spotify::unlink);}
    static void menuCurrentSong(){var mod=active;if(mod!=null)mod.request(false);}

    static void menuNextSong() {
        var mod = active;
        if (mod == null || !mod.skipPending.compareAndSet(false, true)) return;
        mod.spotify.run(() -> {
            try {
                mod.spotify.nextSong();
                mod.local("Skipped to the next Spotify track.");
            } catch (IOException e) {
                String message = e.getMessage();
                mod.local(message != null && message.startsWith("Spotify ")
                    ? message : "Spotify could not confirm the skip. Check playback before trying again.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                mod.local("Spotify could not confirm the skip. Check playback before trying again.");
            } finally {
                mod.skipPending.set(false);
            }
        });
    }

    static boolean partySharing(){
        var mod=active;
        return ModulePreferences.enabled(ModulePreferences.Feature.SPOTIFY_PARTY,mod!=null&&mod.legacyPartySharing);
    }
    static void togglePartySharing(){
        boolean next=!partySharing();
        if(ModulePreferences.set(ModulePreferences.Feature.SPOTIFY_PARTY,next)&&!next&&active!=null)
            active.partyReplies.clear();
    }

    /** Raw server party text, on the client thread before chat filtering/rewriting. */
    public static void partyMessage(String text){
        var mod=active;var mc=Minecraft.getInstance();
        if(mod!=null&&partySharing()&&mod.onHypixel()&&ChatLogic.ownPartyTrigger(text,partyIdentity(mc)))mod.request(true);
    }

    /** Use the server's own UUID-matched profile after a rename, rather than Prism's cached name. */
    private static String partyIdentity(Minecraft mc){
        String serverName=null,playerName=null;
        if(mc.player!=null){
            playerName=mc.player.getGameProfile().name();
            if(mc.getConnection()!=null){
                var info=mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if(info!=null)serverName=info.getProfile().name();
            }
        }
        return ChatLogic.partyIdentity(serverName,playerName,mc.getUser().getName());
    }
    public static void systemMessage(Component message){
        partyMessage(message.getString());
        TrevorTitle.observe(message);
        CommandIslandContext.message(message.getString());
        RngMilestoneAlerts.message(message.getString());
        SvenSolver.chat(message.getString());
    }

    private boolean onHypixel() {
        var server = Minecraft.getInstance().getCurrentServer();
        return server != null && ChatLogic.hypixel(server.ip);
    }

    private void request(boolean party) {
        Minecraft mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        if (party && (!partySharing() || !onHypixel() || connection == null)) return;
        if (party && partyReplies.waiting()) return;
        if (party && lastPartyRequest != 0 && System.nanoTime() - lastPartyRequest < 5_000_000_000L) return;
        if (!pending.compareAndSet(false, true)) { if (!party) local("A Spotify request is already running."); return; }
        long requestedAt=System.nanoTime();
        if (party) lastPartyRequest = requestedAt;
        spotify.request(cached -> {
            try {
                String result = cached!=null?cached:spotify.commandSong();
                mc.execute(() -> {
                    if (party) {
                        if (mc.getConnection() == connection && partySharing() && onHypixel())
                            partyReplies.offer(connection,"pc " + ChatLogic.limit("[DM] " + result, 240),requestedAt);
                    } else local(result);
                });
            } catch (IOException e) {
                // Only our own fixed error messages are safe to show, never HTTP bodies or token values.
                String error = e.getMessage();
                local(error != null && error.startsWith("Spotify ") ? error : "Could not reach Spotify. Check your connection and try again.");
            } catch (Exception e) { local("Could not read Spotify's response. Try again or reconnect through /dm → Spotify."); }
            finally { pending.set(false); }
        });
    }

    private void loginLink(URI uri) {
        DmChat.send(Component.literal("Click here to link Spotify (expires in 5 minutes)")
            .withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(uri))));
    }

    private void local(String message) {
        DmChat.send(message);
    }
}
