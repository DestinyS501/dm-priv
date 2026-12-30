package dev.dm.spotify;

import com.google.gson.JsonParser;
import java.util.Map;

public final class BehaviorTest {
    private static int assertions;
    private static void check(boolean condition) { assertions++; if (!condition) throw new AssertionError("Check " + assertions + " failed"); }
    public static void main(String[] args) throws java.io.IOException {
        trevorAndRenamedParty();
        partyReplySpacing();
        focusLockMotion();
        check(RogueReminder.confirms("123❤   -50 Mana (Speed Boost)   501✎",true));
        check(!RogueReminder.confirms("You used your Mining Speed Boost Pickaxe Ability!",false));
        check(!RogueReminder.confirms("Not enough mana!",false));
        RogueClock timer=new RogueClock();timer.sample(100,0);timer.activate(0);
        timer.sample(699,45_000_000_000L);
        check(!timer.expired(90_000_000_000L)); // A stalled server cannot expire the buff by wall time.
        timer.sample(700,91_000_000_000L);check(timer.expired(91_000_000_000L));
        timer.activate(91_000_000_000L);check(!timer.expired(91_000_000_000L));
        timer.clear();check(!timer.expired(100_000_000_000L));
        RogueClock missing=new RogueClock();missing.activate(1);
        check(!missing.due(31_000_000_001L,false));check(missing.due(31_000_000_001L,true));
        missing.sample(400,20_000_000_001L);check(!missing.due(20_000_000_001L,true));
        missing.sample(600,30_000_000_001L);check(missing.due(30_000_000_001L,true));
        check(ChatLogic.hypixel("mc.hypixel.net:25565"));
        check(ChatLogic.hypixel("HYPIXEL.NET"));
        check(!ChatLogic.hypixel("hypixel.net.evil.com"));
        check(!ChatLogic.hypixel("fakehypixel.net"));
        check(ChatLogic.ownPartyTrigger("§9Party §8> §b[MVP+] Player_1§f: !cl", "Player_1"));
        check(ChatLogic.ownPartyTrigger("Party > Player_1: !cl", "Player_1"));
        check(ChatLogic.ownPartyTrigger("§9Party §8> §b[MVP§9+§b] CatGirlDestiny ●§f: !cl", "CatGirlDestiny"));
        check(ChatLogic.ownPartyTrigger("Party > [MVP++] Player_1 ●: !CL", "player_1"));
        check(ChatLogic.ownPartyTrigger("Party > [MVP+] Player_1 ● ✦: !cl", "Player_1"));
        check(ChatLogic.ownPartyTrigger("Party > [VIP+] Player_1\u00A0●: !cl  ", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Other ●: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Player_1 Other: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Player_1_2 ●: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Player_1 ●: !cl (2)", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Other: Player_1 ●: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Guild > Player_1 ●: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Player_1 ●: !cl\nhello", "Player_1"));
        check(!ChatLogic.ownPartyTrigger(null,"Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Other: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Guild > Player_1: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Other: Party > Player_1: !cl", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Player_1: !cl hello", "Player_1"));
        check(!ChatLogic.ownPartyTrigger("Party > Player_1: [DM] Currently Listening to: !cl", "Player_1"));
        for(String sender:new String[]{"Other","Player_1","mommydestiny"})
            check(ChatLogic.partyTrigger("§9Party > §b[MVP++] "+sender+" ●: !cL"));
        for(String invalid:new String[]{"Guild > Other: !cl","Other: !cl","Party > Other: !cl hello","Party > Other: Party > Me: !cl","Party > Other: [DM] Currently Listening to: !cl","Party > Other: !cl\nhello","Party > Other Person: !cl"})
            check(!ChatLogic.partyTrigger(invalid));
        check(!ChatLogic.partyTrigger(null));
        check(song("{\"is_playing\":false}").equals("Nothing is playing on Spotify."));
        check(song("{\"is_playing\":true,\"item\":null}").equals("No song information is available."));
        check(song("{\"is_playing\":true,\"currently_playing_type\":\"episode\",\"item\":{}}").contains("other than a song"));
        check(song("{\"is_playing\":true,\"item\":{\"name\":\"Song\",\"artists\":[{\"name\":\"A\"},{\"name\":\"B\"}]}}").equals("Currently Listening to: Song — A, B"));
        check(ChatLogic.clean("a\nb\r§\u0000c").equals("abc"));
        String longText = "a".repeat(236) + "🎵" + "z".repeat(20);
        String limited = ChatLogic.limit(longText, 240);
        check(limited.length() <= 240 && limited.endsWith("..."));
        check(!Character.isHighSurrogate(limited.charAt(limited.length() - 4)));
        Map<String, String> form = Map.of("code", "a+b& c=", "state", "xyz");
        check(SpotifyService.parseQuery(SpotifyService.form(form)).equals(form));
        check(SpotifyService.parseQuery(null).isEmpty());
        DragonSplits red = new DragonSplits(10_000_000_000L);
        red.hit(10_000_000_000L);
        red.hit(10_999_999_999L);
        red.hit(11_000_000_000L);
        red.hit(13_200_000_000L);
        String summary = red.finish(13_500_000_000L);
        check(summary.equals("landed 4 arrows | 0–1s: 2 | 1–2s: 1 | 2–3s: 0 | 3–3.50s: 1"));
        check(red.finish(14_000_000_000L) == null);
        DragonSplits missed = new DragonSplits(0);
        missed.hit(-1);
        check(missed.finish(2_000_000_000L) == null);
        DragonSplits delayed = new DragonSplits(0);
        delayed.hit(2_100_000_000L);
        check(delayed.finish(3_000_000_000L).equals("landed 1 arrows | 0–1s: 0 | 1–2s: 0 | 2–3s: 1"));
        DragonSplits blue = new DragonSplits(0);
        blue.hit(100_000_000L);
        check(blue.finish(200_000_000L).equals("landed 1 arrows | 0–0.20s: 1"));
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        assertions+=CorpseChecks.run();
        assertions+=CommandChecks.run();
        assertions+=CommandBindingChecks.run();
        assertions+=RagnarokChecks.run();
        assertions+=ChatChecks.run();
        assertions+=FireVeilChecks.run();
        assertions+=RarePulseChecks.run();
        assertions+=FishingChecks.run();
        assertions+=SvenChecks.run();
        assertions+=WispLanternChecks.run();
        assertions+=LoadoutTitleChecks.run();
        assertions+=RareDropChecks.run();
        assertions+=LibraryChecks.run();
        assertions+=EconomyToolsChecks.run();
        assertions+=ReliabilityChecks.run();
        assertions+=WordChecks.run();
        assertions+=MobNameChecks.run();
        assertions+=TooltipScrollChecks.run();
        assertions+=RngMilestoneChecks.run();
        assertions+=KatanaChecks.run();
        assertions+=TitleFontChecks.run();
        assertions+=DarkEndChecks.run();
        assertions+=LaserTintChecks.run();
        assertions+=HurtFlashChecks.run();
        assertions+=VoidgloomLaserChecks.run();
        assertions+=HollowsChecks.run();
        assertions+=HollowsScanChecks.run();
        assertions+=SpawnCycleChecks.run();
        assertions+=MixinSelectorChecks.run();
        assertions+=MigrationChecks.run();
        check(!new InventoryHud.Settings().enabled && !new InventoryHud.Settings().imageEnabled);
        check(!new CorpseEsp.Settings().enabled && !new SlayerSpawnMarker.Settings().enabled);
        check(!new SlayerVisuals.Settings().enabled);
        var freshHollows = new HollowsStructures.Settings();
        check(!freshHollows.enabled && !freshHollows.blockScan && !freshHollows.throughWalls);
        for (var feature : ModulePreferences.Feature.values()) check(!ModulePreferences.enabled(feature));
        assertions+=SpotifyChecks.run();
        assertions+=SpotifyGlassChecks.run();
        assertions+=ArtworkRequestChecks.run();
        assertions+=SpotifyLyricsChecks.run();
        assertions+=KaraokeChecks.run();
        assertions+=ScaleMeChecks.run();
        assertions+=GifChecks.run();
        var emojiText = net.minecraft.network.chat.Component.literal("Hi :heart: :smile: :missing:")
            .withColor(0xFF2EB2);
        var emojiRendered = ChatEmoji.render(emojiText);
        check(emojiRendered.getSiblings().stream().filter(c -> c.getContents() instanceof net.minecraft.network.chat.contents.ObjectContents).count()==2);
        check(emojiRendered.getString().contains(":missing:"));
        check(EmojiCatalog.all().size() == 3567);
        check(EmojiCatalog.find("keycap_asterisk") == EmojiCatalog.find("asterisk"));
        check(EmojiCatalog.find("trollformation") != null);
        check(EmojiCatalog.all().stream().allMatch(emoji -> EmojiCatalog.class.getResource(
            "/assets/spotify_dm/textures/gui/sprites/chat_emoji/" + emoji.name() + ".png") != null));
        check(emojiRendered.getStyle().equals(emojiText.getStyle()));
        check(emojiText.getString().equals("Hi :heart: :smile: :missing:"));
        var emojiUrl = net.minecraft.network.chat.Component.literal("https://example.com/:heart: ");
        check(ChatEmoji.render(emojiUrl) == emojiUrl);
        var emojiSibling = net.minecraft.network.chat.Component.literal("Player: ")
            .append(net.minecraft.network.chat.Component.literal(":star:").withColor(0xFFEAAA));
        var emojiWithPrefix = ChatEmoji.render(emojiSibling);
        check(emojiWithPrefix.getString().startsWith("Player: ") && emojiWithPrefix.getSiblings().getFirst().getSiblings().stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.ObjectContents));
        check(emojiWithPrefix.getSiblings().getFirst().getStyle().equals(emojiSibling.getSiblings().getFirst().getStyle()));
        try {
            var health=net.minecraft.world.entity.LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
            health.setAccessible(true);
            check(((net.minecraft.network.syncher.EntityDataAccessor<?>)health.get(null)).id()==9);
        } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
        check(DragonTracker.reportsDeath(healthPacket(9,0f)));
        check(DragonTracker.reportsDeath(healthPacket(9,-1f)));
        check(!DragonTracker.reportsDeath(healthPacket(9,100f)));
        check(!DragonTracker.reportsDeath(healthPacket(8,0f)));
        check(red.firstHitMillis()==0);
        check(delayed.firstHitMillis()==2100);
        check(missed.firstHitMillis()==null);
        blue.hit(500_000_000L);check(blue.total()==1);
        check(ChatLogic.songTitle(JsonParser.parseString("{\"is_playing\":true,\"currently_playing_type\":\"track\",\"item\":{\"name\":\"Song Name\",\"artists\":[{\"name\":\"Artist\"}]}}").getAsJsonObject()).equals("Song Name"));
        check(ChatLogic.songTitle(JsonParser.parseString("{\"is_playing\":false,\"item\":{\"name\":\"Paused Song\"}}").getAsJsonObject()).isEmpty());
        check(ChatLogic.songTitle(JsonParser.parseString("{\"is_playing\":true,\"item\":null}").getAsJsonObject()).isEmpty());
        check(ChatLogic.songTitle(JsonParser.parseString("{\"is_playing\":true,\"currently_playing_type\":\"episode\",\"item\":{\"name\":\"Podcast\"}}").getAsJsonObject()).isEmpty());
        check(ChatLogic.songTitle(JsonParser.parseString("{\"is_playing\":true,\"item\":{}}").getAsJsonObject()).isEmpty());
        check(ChatLogic.songTitle(JsonParser.parseString("{}").getAsJsonObject()).isEmpty());

        // Replay real collapsed/colored chat while preserving player chat, NoPo and rare drops.
        check(SlayerData.hiddenLine("  SLAYER QUEST COMPLETE! (471)"));
        check(!SlayerData.hiddenLine("    §dRNG Meter §f- §d10,071,058 Stored XP"));
        check(!SlayerData.hiddenLine("    §dRNG Meter §f- §d24,993,658 Stored XP (273)"));
        check(!SlayerData.hiddenLine("Current RNG Meter: 24,993,658"));
        check(SlayerData.hiddenLine("Zombie Slayer LVL 9 - LVL MAXED OUT! (470)"));
        check(SlayerData.hiddenLine("Wolf Slayer LVL 8 - Next LVL in 454,953 XP!"));
        check(SlayerData.hiddenLine("[SkyHanni] Slayer quest took §b2s§e to complete. (32)"));
        check(SlayerData.hiddenLine("[SkyHanni] It took §b3.7s§e to kill §4Sven Packmaster 4"));
        check(SlayerData.hiddenLine("Your Slayer Kill gave you 200 HP healing for 10 seconds! (471)"));
        for(String keep:java.util.List.of("[NoPo] Slayer quest took 3s to complete.",
            "Guild > Player: SLAYER QUEST COMPLETE!","Party > Player: RNG Meter - 123 Stored XP",
            "CRAZY RARE DROP! Warden Heart", "[SkyHanni] Rare drop notification", "SLAYER QUEST FAILED!",
            "SLAYER QUEST STARTED!", "You set your Sven Packmaster RNG Meter to drop Celeste Dye!"))check(!SlayerData.hiddenLine(keep));
        var slayer=new SlayerData();
        slayer.observe("Wolf Slayer LVL 8 - Next LVL in 454,953 XP!",10);
        slayer.observe("§dRNG Meter §f- §d591,719 Stored XP",11);
        check(slayer.current==SlayerData.Kind.WOLF&&slayer.stats(SlayerData.Kind.WOLF).meter==591719);
        check(slayer.stats(SlayerData.Kind.WOLF).toNext==454953);
        slayer.observe("Zombie Slayer LVL 9 - LVL MAXED OUT! (471)",12);
        slayer.observe("RNG Meter - 10,071,058 Stored XP",13);
        check(slayer.stats(SlayerData.Kind.ZOMBIE).meter==10071058&&slayer.stats(SlayerData.Kind.WOLF).meter==591719);
        slayer.updateXp(SlayerData.Kind.ZOMBIE,7830500,14);
        check(slayer.stats(SlayerData.Kind.ZOMBIE).delta==0); // Initial cache load is not a kill.
        slayer.updateXp(SlayerData.Kind.ZOMBIE,7832000,15);
        check(slayer.stats(SlayerData.Kind.ZOMBIE).delta==1500); // Not the RNG meter's 1,650 XP.
        slayer.updateXp(SlayerData.Kind.ZOMBIE,7830000,16);
        check(slayer.stats(SlayerData.Kind.ZOMBIE).delta==0);
        slayer.observe("You set your Sven Packmaster RNG Meter to drop Celeste Dye!",17);
        SlayerGoals.select(slayer,SlayerData.Kind.WOLF,"","Celeste Dye",-1);
        check(slayer.stats(SlayerData.Kind.WOLF).goal==25000000);
        slayer.observe("You reset your selected drop for your Sven Packmaster RNG Meter!",18);
        check(slayer.stats(SlayerData.Kind.WOLF).item.isEmpty()&&slayer.stats(SlayerData.Kind.WOLF).goalKnown);
        check(SlayerData.ratio(5,10)==0.5&&SlayerData.ratio(20,10)==1&&SlayerData.ratio(-1,10)==0&&SlayerData.ratio(20,0)==0);
        var selected=new SlayerMenu.Item("Warden Heart","WARDEN_HEART",java.util.List.of("§a§lSELECTED"));
        var selection=SlayerMenu.read("Revenant Horror RNG Meter",java.util.List.of(selected));
        check(selection!=null&&selection.kind()==SlayerData.Kind.ZOMBIE);
        check(SlayerMenu.read("Large Chest",java.util.List.of(selected))==null);
        check(SlayerMenu.read("Catacombs RNG Meter",java.util.List.of(selected))==null);
        check(SlayerMenu.read("Revenant Horror RNG Meter",java.util.List.of())==null); // Paged menus cannot clear a goal.
        var slots=new java.util.ArrayList<SlayerMenu.Item>();
        for(int i=0;i<36;i++)slots.add(new SlayerMenu.Item("","",java.util.List.of()));
        slots.set(35,new SlayerMenu.Item("RNG Meter","",java.util.List.of("Revenant Horror","","Selected Drop","None")));
        selection=SlayerMenu.read("Slayer",slots);
        check(selection!=null&&selection.name().isEmpty());
        SlayerGoals.select(slayer,SlayerData.Kind.ZOMBIE,"WARDEN_HEART","Warden Heart",1234567);
        check(slayer.stats(SlayerData.Kind.ZOMBIE).goal==1234567); // A live requirement takes priority.

        // Completed bosses and their raw RNG summaries drive rates, independently of XP caches.
        long second=1_000_000_000L;
        var pace=new SlayerRate();
        check(Double.isNaN(pace.killsPerHour(0))&&Double.isNaN(pace.etaSeconds(100,1000,0)));
        pace.kill(0);pace.meter(1000,0);
        pace.kill(10*second);pace.meter(2650,10*second);
        check(Double.isNaN(pace.killsPerHour(10*second))); // Two full intervals are required.
        pace.meter(900000,10*second+1); // Duplicate chat/cache reads cannot inflate gains.
        pace.kill(20*second);pace.meter(4300,20*second);
        check(Math.abs(pace.killsPerHour(20*second)-360)<0.001);
        check(Math.abs(pace.etaSeconds(4300,5950,20*second)-10)<0.001);
        check(Math.abs(pace.killsPerHour(30*second)-240)<0.001); // Real pauses/lag lower the measured pace.
        check(Math.abs(pace.etaSeconds(4300,5950,30*second)-15)<0.001);
        check(pace.etaSeconds(5950,5950,30*second)==0);
        check(Double.isNaN(pace.etaSeconds(4300,-1,30*second)));
        check(pace.killsPerHour(321*second)==0&&pace.paused(321*second));
        check(Double.isNaN(pace.etaSeconds(4300,5950,321*second)));
        pace.kill(400*second);pace.meter(5950,400*second);
        check(Double.isNaN(pace.killsPerHour(400*second))); // A long break cannot reuse stale intervals.
        pace.kill(410*second);pace.meter(7600,410*second);
        pace.kill(420*second);pace.meter(9250,420*second);
        check(Math.abs(pace.killsPerHour(420*second)-360)<0.001);
        var resetPace=new SlayerRate();
        resetPace.kill(0);resetPace.meter(1000,0);
        resetPace.kill(10*second);resetPace.meter(2000,10*second);
        resetPace.kill(20*second);resetPace.meter(0,20*second);
        check(Double.isNaN(resetPace.etaSeconds(0,2000,20*second))); // RNG drop/reset needs a new baseline.
        resetPace.kill(30*second);resetPace.meter(500,30*second);
        resetPace.kill(40*second);resetPace.meter(1000,40*second);
        check(Math.abs(resetPace.etaSeconds(1000,2000,40*second)-20)<0.001);
        var replay=new SlayerData();
        for(int i=0;i<3;i++){
            long now=i*2*second;
            replay.observe("SLAYER QUEST COMPLETE!\nZombie Slayer LVL 9 - LVL MAXED OUT!\nRNG Meter - "+(1000+i*1650)+" Stored XP",now);
            replay.observe("Zombie Slayer LVL 9 - LVL MAXED OUT! (3)",now+1); // A rewritten summary has no completion header.
        }
        check(Math.abs(replay.stats(SlayerData.Kind.ZOMBIE).rate.killsPerHour(4*second)-1800)<0.001);
        check(Math.abs(replay.stats(SlayerData.Kind.ZOMBIE).rate.etaSeconds(4300,5950,4*second)-2)<0.001);
        check(Double.isNaN(replay.stats(SlayerData.Kind.WOLF).rate.killsPerHour(4*second)));
        replay.resetRates();
        check(Double.isNaN(replay.stats(SlayerData.Kind.ZOMBIE).rate.killsPerHour(4*second)));
        check(replay.stats(SlayerData.Kind.ZOMBIE).meter==4300); // World changes reset pace, not known progress.
        var cachedOnly=new SlayerData();
        cachedOnly.current=SlayerData.Kind.ZOMBIE;
        for(int i=0;i<3;i++){
            cachedOnly.updateXp(SlayerData.Kind.ZOMBIE,100000+i*1500,i*second);
            cachedOnly.observe("RNG Meter - "+(1000+i*1650)+" Stored XP",i*second);
        }
        check(Double.isNaN(cachedOnly.stats(SlayerData.Kind.ZOMBIE).rate.killsPerHour(2*second)));
        check(Double.isNaN(cachedOnly.stats(SlayerData.Kind.ZOMBIE).rate.etaSeconds(4300,5950,2*second)));
        check(SlayerRate.duration(10.1).equals("11s"));
        check(SlayerRate.duration(3660).equals("1h 1m"));
        check(SlayerRate.duration(90000).equals("1d 1h"));

        check("Atoned Horror".equals(SlayerSpawnCue.parse("§c§lSLAYER BOSS: §aThe §4Atoned Horror §aspawned!")));
        check("Revenant Horror".equals(SlayerSpawnCue.parse("  SLAYER BOSS: The Revenant Horror has spawned! (2)")));
        for(String boss:java.util.List.of("Revenant Horror","Atoned Horror","Tarantula Broodfather","Sven Packmaster","Voidgloom Seraph","Inferno Demonlord","Riftstalker Bloodfiend"))
            check(boss.equals(SlayerSpawnCue.parse("SLAYER BOSS: The "+boss+" spawned!")));
        for(String keep:java.util.List.of("Party > Player: SLAYER BOSS: The Atoned Horror spawned!",
            "Guild > Player: SLAYER BOSS: The Atoned Horror spawned!","[NoPo] SLAYER BOSS: The Atoned Horror spawned!",
            "SLAYER BOSS: The Revenant Champion spawned!","SLAYER BOSS: The Zombie spawned!","SLAYER QUEST STARTED!"))
            check(SlayerSpawnCue.parse(keep)==null);
        var spawnCue=new SlayerSpawnCue();
        check(spawnCue.observe("SLAYER BOSS: The Atoned Horror spawned!",0));
        check(spawnCue.boss().equals("Atoned Horror")&&spawnCue.opacity(-1)==0&&spawnCue.opacity(0)==0);
        check(spawnCue.headline().equals("BOSS SPAWNED")&&!spawnCue.cocooned());
        check(spawnCue.opacity(120_000_000L)==1);
        check(!spawnCue.observe("SLAYER BOSS: The Atoned Horror spawned!",150_000_000L));
        check(spawnCue.opacity(1_375_000_000L)==0.5);
        check(spawnCue.opacity(1_500_000_000L)==0); // A duplicate cannot extend the title.
        check(spawnCue.observe("Other info\nSLAYER BOSS: The Sven Packmaster spawned!",2_000_000_000L));
        check(spawnCue.boss().equals("Sven Packmaster")&&spawnCue.opacity(2_120_000_000L)==1);
        spawnCue.clear();check(spawnCue.boss()==null&&spawnCue.opacity(2_150_000_000L)==0);

        // Actual logged spawn punctuation and the server's personal cocoon message.
        check("Atoned Horror".equals(SlayerSpawnCue.parse("SLAYER BOSS! The Atoned Horror spawned!")));
        check(SlayerSpawnCue.isCocoon("  §a§lYOU COCOONED YOUR SLAYER BOSS (2)"));
        check(!SlayerSpawnCue.isCocoon("Party > Player: YOU COCOONED YOUR SLAYER BOSS"));
        check(!SlayerSpawnCue.isCocoon("[NoPo] YOU COCOONED YOUR SLAYER BOSS"));
        check(spawnCue.observe("SLAYER BOSS! The Atoned Horror spawned!",3_000_000_000L));
        check(spawnCue.observe("  YOU COCOONED YOUR SLAYER BOSS",3_200_000_000L)); // A quick cocoon is not a duplicate spawn.
        check(spawnCue.boss().equals("Atoned Horror")&&spawnCue.opacity(3_320_000_000L)==1);
        check(spawnCue.headline().equals("COCOON")&&spawnCue.cocooned());
        check(!spawnCue.observe("  YOU COCOONED YOUR SLAYER BOSS (2)",3_250_000_000L));
        check(spawnCue.opacity(4_700_000_000L)==0); // Duplicate cocoon does not extend the alert.
        spawnCue.clear();
        check(spawnCue.observe("YOU COCOONED YOUR SLAYER BOSS",5_000_000_000L));
        check(spawnCue.boss().equals("Your Slayer Boss")); // No stale boss name when joining mid-fight.
        check(!spawnCue.observe("Guild > Player: YOU COCOONED YOUR SLAYER BOSS",6_000_000_000L));
        check(spawnCue.headline().equals("COCOON"));
        check(!spawnCue.observe("SLAYER BOSS! The Sven Packmaster spawned!",6_500_000_000L)||spawnCue.boss().equals("Sven Packmaster"));
        check(spawnCue.boss().equals("Sven Packmaster")&&spawnCue.headline().equals("COCOON")); // Names the cocooned boss; no restart.
        spawnCue.observe("SLAYER QUEST STARTED!",6_900_000_000L);
        check(spawnCue.observe("SLAYER BOSS! The Sven Packmaster spawned!",7_000_000_000L)); // Next encounter is fresh.
        check(spawnCue.headline().equals("BOSS SPAWNED")&&!spawnCue.cocooned());

        var phase=new SlayerSpawnPhase();
        var grinding=java.util.List.of("Slayer Quest","Revenant Horror V","(9,900/10,000) Combat XP");
        var full=java.util.List.of("Slayer Quest","Revenant Horror V","(10k/10k) Combat XP");
        var fighting=java.util.List.of("Slayer Quest","Revenant Horror V","Slay the boss!");
        check(!phase.observe(fighting)); // Joining an existing boss fight must not fabricate an early spawn.
        check(!phase.observe(java.util.List.of("9,900/10,000 Combat XP")));
        phase.chat("SLAYER QUEST STARTED!");
        check(!phase.observe(grinding)); // Never warn at 99%, even with nearby particles.
        check(phase.observe(full)); // Exact personal XP completion can precede the spawn chat.
        check(!phase.observe(full)&&!phase.observe(fighting));
        var earlyCue=new SlayerSpawnCue();earlyCue.early(0);
        check(earlyCue.opacity(120_000_000L)==1);
        check(!earlyCue.observe("SLAYER BOSS! The Atoned Horror spawned!",2_000_000_000L));
        check(earlyCue.boss().equals("Atoned Horror")&&earlyCue.opacity(2_120_000_000L)==0); // No delayed second title.
        check(!earlyCue.observe("SLAYER BOSS! The Atoned Horror spawned!",2_100_000_000L));
        check(earlyCue.observe("YOU COCOONED YOUR SLAYER BOSS",2_200_000_000L));
        check(earlyCue.headline().equals("COCOON")&&earlyCue.opacity(2_320_000_000L)==1);
        phase.chat("SLAYER QUEST STARTED!");
        check(!phase.observe(fighting)); // Stale boss text immediately after quest-start is not a new spawn.
        check(!phase.observe(grinding)&&phase.observe(fighting));
        phase.chat("YOU COCOONED YOUR SLAYER BOSS");
        check(!phase.observe(grinding)&&!phase.observe(fighting));
        phase.clear();phase.chat("SLAYER BOSS! The Atoned Horror spawned!");
        check(!phase.observe(grinding)&&!phase.observe(fighting)); // Chat-first confirmation also blocks repeats.
        phase.clear();
        check(!phase.observe(java.util.List.of("Slayer Quest","Revenant Horror V","(0/0) Combat XP")));
        check(!phase.observe(fighting));
        check(!phase.observe(java.util.List.of("Slayer Quest","Riftstalker Bloodfiend V","(39/40) Kills")));
        check(phase.observe(java.util.List.of("Slayer Quest","Riftstalker Bloodfiend V","(40/40) Kills")));
        var location=new SlayerSpawnLocation();
        var origin=new SlayerSpawnLocation.Point(10,64,10);
        var cloud=new SlayerSpawnLocation.Point(10.2,65,10.1);
        location.death(1,origin,false,0);
        location.particle(cloud,1,10_000_000L);location.particle(cloud,2,20_000_000L);
        check(location.point(30_000_000L)==null); // Nearby players' effects alone cannot arm a personal marker.
        location.arm(40_000_000L);
        check(location.point(50_000_000L).equals(origin)); // Cues received just before the sidebar are retained.
        location.arm(11_000_000_000L);
        check(location.point(12_100_000_000L)==null); // A repeated signal cannot extend the window.
        location.clear();location.arm(0);location.death(1,origin,true,0);
        location.particle(cloud,1,0);location.particle(cloud,1,10_000_000L);
        check(location.point(20_000_000L)==null); // Repeated generic enchant particles are insufficient.
        location.particle(new SlayerSpawnLocation.Point(20,65,20),2,30_000_000L);
        check(location.point(40_000_000L)==null); // Another player's distant effects cannot match this death.
        location.particle(cloud,4,50_000_000L);
        check(location.point(60_000_000L).equals(origin));
        location.boss(new SlayerSpawnLocation.Point(10.1,64,10),100_000_000L);
        check(location.opacity(275_000_000L)==1); // Boss identification confirms; it does not fade the marker.
        check(location.opacity(2_875_000_000L)==.5); // Fades at the end of its own 3s hold, from first display (50ms).
        check(location.point(3_050_000_000L)==null); // Still never a permanent ground box.
        location.clear();location.arm(0);location.death(1,origin,true,0);location.particle(cloud,1,0);location.particle(cloud,2,0);
        location.boss(new SlayerSpawnLocation.Point(30,64,30),100_000_000L);
        check(location.point(100_000_000L)==null); // Contradictory owned-boss position clears the candidate.
        location.clear();location.arm(0);location.death(1,origin,false,0);
        var secondPoint=new SlayerSpawnLocation.Point(11,64,10);
        location.death(2,secondPoint,false,0);location.particle(cloud,1,0);location.particle(cloud,2,0);
        check(location.point(1)==null); // Ambiguous simultaneous deaths stay unmarked.
        location.death(2,secondPoint,true,10_000_000L);
        check(location.point(20_000_000L).equals(secondPoint)); // Personal damage resolves that ambiguity.
        location.clear();location.death(1,origin,true,0);location.arm(4_000_000_000L);
        location.particle(cloud,1,4_010_000_000L);location.particle(cloud,2,4_020_000_000L);
        check(location.point(4_030_000_000L)==null); // Old deaths cannot become a later spawn location.
        location.clear();location.arm(0);location.boss(origin,100_000_000L);
        check(location.point(120_000_000L).equals(origin)); // Server-confirmed ownership is a safe late fallback.
        location.clear();check(location.point(1)==null&&!location.waiting(1));
        location.arm(0);location.death(1,new SlayerSpawnLocation.Point(Double.NaN,64,10),true,0);
        location.particle(cloud,1,0);location.particle(cloud,2,0);
        check(location.point(1)==null);
        var playerPos=new net.minecraft.world.phys.Vec3(0,100,0);
        var activePos=new net.minecraft.world.phys.Vec3(0,100,5);
        var activeBox=new net.minecraft.world.phys.AABB(-.3,100,4.7,.3,101.8,5.3);
        check(SlayerRenderBounds.drawable(false,activePos,playerPos,activeBox));
        check(!SlayerRenderBounds.drawable(true,activePos,playerPos,activeBox)); // Hidden parent during demon split.
        var parked=new net.minecraft.world.phys.Vec3(0,500,5);
        check(!SlayerRenderBounds.drawable(false,parked,playerPos,activeBox.move(0,400,0))); // Position can update before invisibility.
        check(!SlayerRenderBounds.drawable(false,new net.minecraft.world.phys.Vec3(200,100,0),playerPos,activeBox.move(200,0,0)));
        check(SlayerRenderBounds.drawable(false,activePos,playerPos,activeBox)); // Main boss immediately resumes when it returns.
        check(SlayerRenderBounds.interpolate(activeBox,parked,activePos,.25f).equals(activeBox)); // No sky-length return interpolation.
        check(SlayerRenderBounds.interpolate(activeBox,activePos.add(0,0,-1),activePos,.5f).equals(activeBox.move(0,0,-.5)));
        check(!SlayerRenderBounds.drawable(false,activePos,playerPos,new net.minecraft.world.phys.AABB(0,100,0,1,500,1)));
        check(!SlayerRenderBounds.drawable(false,new net.minecraft.world.phys.Vec3(Double.NaN,100,0),playerPos,activeBox));
        check(SlayerRenderBounds.interpolate(activeBox,activePos,activePos,Float.NaN).equals(activeBox));
        assertions+=GoalChecks.run();
        assertions+=GeneralToolsChecks.run();
        assertions+=InventoryGridChecks.run();
        assertions+=InventoryImageChecks.run();
        System.out.println("Passed " + assertions + " behavior checks.");
    }
    private static void focusLockMotion(){
        check(Math.abs(FocusLockMotion.zoom(0)-1.12)<0.00001);
        check(FocusLockMotion.zoom(0.3)==1);
        check(FocusLockMotion.zoom(1.9)==1);
        check(FocusLockMotion.bracketOpacity(0)==0);
        check(FocusLockMotion.bracketOpacity(0.25)==1);
        check(FocusLockMotion.bracketOpacity(0.36)==1);
        check(FocusLockMotion.bracketOpacity(0.7)==0);
        check(FocusLockMotion.bracketOpacity(1.9)==0);
        check(FocusLockMotion.pad(0)==9);
        check(Math.abs(FocusLockMotion.pad(0.3)-16/6.0)<0.00001);
        check(FocusLockMotion.lift(1.7)==0);
        check(FocusLockMotion.lift(2)==1);
        check(Math.abs(FocusLockMotion.fit(1,1000,600,65,9)-2.4)<0.00001);
        for(int width:new int[]{320,640,1000})for(double saved:new double[]{0.5,1.2592450072433774,3}){
            int rawWidth=76,height=180;float scale=FocusLockMotion.fit(saved,width,height,rawWidth,9);
            check(scale>0&&scale<=saved*2.4+0.00001);
            for(int tick=0;tick<=40;tick++){
                double age=tick/20.0,span=(rawWidth*FocusLockMotion.zoom(age)+2*FocusLockMotion.pad(age))*scale;
                check(span<=width-14);
                check((9*FocusLockMotion.zoom(age)+2*FocusLockMotion.pad(age))*scale<=height-14);
                check(FocusLockMotion.bracketOpacity(age)>=0&&FocusLockMotion.bracketOpacity(age)<=1);
            }
        }
    }
    private static void partyReplySpacing(){
        Object connection=new Object(),other=new Object();var queue=new PartyReplyQueue();
        long now=20_000_000_000L;
        queue.activity(now);check(queue.offer(connection,"pc song",now));
        check(!queue.offer(connection,"pc duplicate",now));
        check(queue.take(connection,true,now+PartyReplyQueue.GAP-1)==null);
        check(queue.take(connection,true,now+PartyReplyQueue.GAP).equals("pc song"));
        check(!queue.waiting());check(queue.take(connection,true,now+PartyReplyQueue.GAP+1)==null);
        check(queue.offer(connection,"pc later",now));queue.activity(now+1_500_000_000L);
        check(queue.take(connection,true,now+PartyReplyQueue.GAP)==null);
        check(queue.take(connection,true,now+3_500_000_000L).equals("pc later"));
        check(queue.offer(connection,"pc old connection",now));check(queue.take(other,true,now+PartyReplyQueue.GAP)==null);check(!queue.waiting());
        check(queue.offer(connection,"pc wrong server",now));check(queue.take(connection,false,now+PartyReplyQueue.GAP)==null);check(!queue.waiting());
        check(queue.offer(connection,"pc expired",now));check(queue.take(connection,true,now+PartyReplyQueue.MAX_AGE)==null);check(!queue.waiting());
        var slowFetch=new PartyReplyQueue();check(slowFetch.offer(connection,"pc fetched",now));
        check(slowFetch.take(connection,true,now+3_000_000_000L).equals("pc fetched"));
    }
    private static void trevorAndRenamedParty(){
        String identity=ChatLogic.partyIdentity("mommydestiny","CatGirlDestiny","CatGirlDestiny");
        check(identity.equals("mommydestiny"));
        check(ChatLogic.ownPartyTrigger("§9Party §8> §b[MVP§9+§b] mommydestiny ●§f: !cl",identity));
        check(!ChatLogic.ownPartyTrigger("Party > CatGirlDestiny ●: !cl",identity));
        check(ChatLogic.partyIdentity(null,"RenamedPlayer","OldSession").equals("RenamedPlayer"));
        check(ChatLogic.partyIdentity(null,null,"SessionOnly").equals("SessionOnly"));
        check(ChatLogic.partyIdentity("invalid profile!",null,"SessionOnly").equals("SessionOnly"));
        check(ChatLogic.partyIdentity(null,null,null).isEmpty());
        String[] words={"TRACKABLE","UNTRACKABLE","UNDETECTED","ENDANGERED","ELUSIVE"};
        String[] codes={"f","a","9","5","6"};
        int[] colors={0xFFFFFF,0x55FF55,0x5555FF,0xAA00AA,0xFFAA00};
        for(int i=0;i<words.length;i++){
            // Real log format, including legacy colours and NoPo's collapsed counter.
            var parsed=TrevorRarity.parse(net.minecraft.network.chat.Component.literal(
                "[NPC] Trevor: You can find your §"+codes[i]+"§l"+words[i]+" §fanimal near the §bGlowing Mushroom Cave§f. (10)"));
            check(parsed!=null&&parsed.text().equals(words[i])&&parsed.color()==colors[i]);
            check(parsed.location().equals("Glowing Mushroom Cave")&&parsed.locationColor()==0x55FFFF);
            check(parsed.subtitle().getString().equals("Glowing Mushroom Cave")&&!parsed.subtitle().getStyle().isBold());
            var nativeMessage=net.minecraft.network.chat.Component.literal("[NPC] Trevor: You can find your ")
                .append(net.minecraft.network.chat.Component.literal(words[i]).withColor(colors[i]))
                .append(net.minecraft.network.chat.Component.literal(" animal near the Glowing Mushroom Cave.").withColor(0x55FFFF));
            parsed=TrevorRarity.parse(nativeMessage);
            check(parsed!=null&&parsed.text().equals(words[i])&&parsed.color()==colors[i]);
            check(parsed.title().getString().equals(words[i])&&parsed.title().getStyle().getColor().getValue()==colors[i]);
            check(parsed.location().equals("Glowing Mushroom Cave")&&parsed.locationColor()==0x55FFFF);
        }
        var desert=TrevorRarity.parse(net.minecraft.network.chat.Component.literal("[NPC] Trevor: You can find your §a§lUNTRACKABLE §fanimal near the §eDesert Mountain§f. (2)"));
        check(desert.location().equals("Desert Mountain")&&desert.locationColor()==0xFFFF55);
        var cave=TrevorRarity.parse(net.minecraft.network.chat.Component.literal("[NPC] Trevor: You can find your §6§lELUSIVE §fanimal near the §2Overgrown Mushroom Cave§f."));
        check(cave.location().equals("Overgrown Mushroom Cave")&&cave.locationColor()==0x00AA00&&cave.color()==0xFFAA00);
        var oasis=TrevorRarity.parse(net.minecraft.network.chat.Component.literal("[NPC] Trevor: You can find your §fTRACKABLE animal near §bOasis§f."));
        check(oasis.location().equals("Oasis")&&oasis.locationColor()==0x55FFFF);
        float subtitleFit=FocusLockMotion.fit(3,320,180,130,15);
        check((130*FocusLockMotion.MAX_ZOOM+2*FocusLockMotion.MAX_PAD)*subtitleFit<=320-14);
        check((15*FocusLockMotion.MAX_ZOOM+2*FocusLockMotion.MAX_PAD)*subtitleFit<=180-14);
        var inherited=net.minecraft.network.chat.Component.empty().withColor(0x123456)
            .append(net.minecraft.network.chat.Component.literal("[NPC] Trevor: You can find your UNDETECTED animal near Oasis."));
        check(TrevorRarity.parse(inherited).color()==0x123456);
        var splitWord=net.minecraft.network.chat.Component.literal("[NPC] Trevor: You can find your ")
            .append(net.minecraft.network.chat.Component.literal("UN").withColor(0xAA00AA))
            .append(net.minecraft.network.chat.Component.literal("TRACKABLE").withColor(0xAA00AA))
            .append(" animal near Oasis.");
        check(TrevorRarity.parse(splitWord).color()==0xAA00AA);
        for(String ignored:java.util.List.of(
            "Party > Player: [NPC] Trevor: You can find your TRACKABLE animal near Oasis.",
            "[NPC] Someone: You can find your TRACKABLE animal near Oasis.",
            "[NPC] Trevor: You will have 10 minutes to find the mob from when you accept the task.",
            "[NPC] Trevor: You can find your trackable animal near Oasis.",
            "[NPC] Trevor: You can find your TRACKABLE animal near Oasis.\nExtra text"))
            check(TrevorRarity.parse(net.minecraft.network.chat.Component.literal(ignored))==null);
        check(TrevorRarity.parse(null)==null);
        check(TrevorRarity.opacity(0,1)==0);
        check(TrevorRarity.opacity(1,1)==1);
        check(TrevorRarity.opacity(1,1_700_000_001L)==1);
        check(Math.abs(TrevorRarity.opacity(1,1_850_000_001L)-0.5)<0.00001);
        check(TrevorRarity.opacity(1,2_000_000_001L)==0);
        check(TrevorRarity.opacity(10,9)==0);
    }
    private static net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket healthPacket(int slot,float health) {
        return new net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket(123,java.util.List.of(
            new net.minecraft.network.syncher.SynchedEntityData.DataValue<>(slot,net.minecraft.network.syncher.EntityDataSerializers.FLOAT,health)));
    }
    private static String song(String value) { return ChatLogic.song(JsonParser.parseString(value).getAsJsonObject()); }
}
