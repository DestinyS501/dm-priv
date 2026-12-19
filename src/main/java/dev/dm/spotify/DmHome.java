package dev.dm.spotify;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;
import java.util.function.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

/** Native feature library. Cards/text are cached; scrolling moves and clips existing widgets. */
public final class DmHome extends Screen {
    enum Category {
        SLAYER("Slayer","Bosses, alerts, visuals and slayer profit.",DmIcons.SWORDS),
        MINING("Mining","Corpses, fossils, reminders and Hollows landmarks.",DmIcons.PICK),
        FISHING("Fishing","Your rod, catches and rare-creature effects.",DmIcons.FISH),
        ECONOMY("Economy","Item values, craft flips and profit tracker prices.",DmIcons.GRID),
        COMBAT("Combat","Ability timers, dungeon arrows and hit effects.",DmIcons.BLADE),
        CHAT("Chat","Channels, repeated messages, highlights, GIFs and emoji.",DmIcons.CHAT),
        SPOTIFY("Spotify","Your music, styled your way.",DmIcons.MUSIC),
        GENERAL("General","HUDs, lettering, your model and keybinds.",DmIcons.TOOLS);
        final String title,summary;final DmIcons icon;
        Category(String title,String summary,DmIcons icon){this.title=title;this.summary=summary;this.icon=icon;}
    }
    record Feature(Category category,String id,String title,String description,DmIcons icon,BooleanSupplier state,Runnable toggle,Runnable open,BooleanSupplier available){
        boolean usable(){return available==null||available.getAsBoolean();}
    }
    /**
     * One individual feature: its own menu, optional switch, and a /dm &lt;cmd&gt; gui command.
     * Library cards are {@link Group}s of one or more parts; command-only parts have no card.
     */
    record Part(Category category,String id,String title,String description,DmIcons icon,BooleanSupplier state,Runnable toggle,Runnable open,BooleanSupplier available){
        boolean usable(){return available==null||available.getAsBoolean();}
        String cmd(){return COMMANDS.getOrDefault(id,id.replace("-",""));}
        boolean commandOnly(){return COMMAND_ONLY.contains(id);}
    }
    /** A library card. Several parts open a small hub page listing each part's switch and menu. */
    record Group(Category category,String id,String cmd,String title,String description,DmIcons icon,List<String> parts){}
    /** Short command names for /dm &lt;name&gt; gui. Unlisted ids use the id without dashes. */
    static final Map<String,String> COMMANDS=Map.ofEntries(
        Map.entry("boss-title","bosstitle"),Map.entry("spawn-marker","spawnmarker"),Map.entry("drop-sounds","dropsounds"),Map.entry("rng-alert","rngalert"),
        Map.entry("laser-timer","lasertimer"),Map.entry("slayer-progress","slayerhud"),Map.entry("slayer-profit","slayertracker"),Map.entry("rng-goal","rnggoal"),
        Map.entry("ionic-slayer","ionic"),Map.entry("corpses","corpselabels"),Map.entry("corpse-profit","corpsetracker"),Map.entry("fossil-profit","fossiltracker"),
        Map.entry("trevor","trevortitle"),Map.entry("wisp","lantern"),Map.entry("rogue","roguesword"),Map.entry("landmark-types","landmarklabels"),
        Map.entry("fishing-helper","fishinghelper"),Map.entry("fishing-profit","fishingtracker"),Map.entry("rare-pulse","seapulse"),Map.entry("spotify-hud","songdisplay"),
        Map.entry("party-sharing","partysharing"),Map.entry("spotify-account","spotify"),Map.entry("chat-gifs","gifs"),Map.entry("chat-copy","chatcopy"),Map.entry("item-value","itemvalue"),
        Map.entry("hud-editor","huds"),Map.entry("hurt-flash","damageflash"),Map.entry("inventory","inventoryhud"),Map.entry("player-scale","scaleme"),
        Map.entry("coordinates","coords"),Map.entry("cursor","nocursorreset"),Map.entry("tooltip-scroll","scrolltooltips"),Map.entry("m7-arrows","m7arrows"));
    /** Small single-purpose features reached only by command. */
    static final Set<String> COMMAND_ONLY=Set.of("trevor","coordinates","reminders","hud-editor");
    /** Where parts live when it differs from the category they were written under. */
    private static final Map<String,Category> HOME=Map.ofEntries(
        Map.entry("dark-end",Category.SLAYER),Map.entry("item-value",Category.ECONOMY),Map.entry("craft-flips",Category.ECONOMY),Map.entry("storage-value",Category.ECONOMY),
        Map.entry("profit-settings",Category.ECONOMY),Map.entry("hurt-flash",Category.COMBAT),Map.entry("ragnarok",Category.COMBAT),Map.entry("fire-veil",Category.COMBAT),
        Map.entry("m7-arrows",Category.COMBAT));
    private static Part feature(Category c,String id,String title,String description,DmIcons icon,BooleanSupplier state,Runnable toggle,Runnable open){return new Part(HOME.getOrDefault(id,c),id,title,description,icon,state,toggle,open,null);}
    private static Part page(Category c,String id,String title,String description,DmIcons icon,Runnable open){return feature(c,id,title,description,icon,null,null,open);}

    /** Library cards, in display order. Every visible part belongs to exactly one card. */
    static List<Group> groups(){
        var S=Category.SLAYER;var M=Category.MINING;var F=Category.FISHING;var E=Category.ECONOMY;var C=Category.COMBAT;var H=Category.CHAT;var P=Category.SPOTIFY;var G=Category.GENERAL;
        return List.of(
            new Group(S,"boss-spawn","bossspawn","Boss spawn","Spawn titles, the spawn ring and beacon.",DmIcons.TARGET,List.of("boss-title","spawn-marker")),
            new Group(S,"boss-highlights","bosshighlights","Boss highlights","Outlines, fill, tracers, boss HUD and the T5 Sven solver.",DmIcons.CUBE,List.of("highlights","sven")),
            new Group(S,"voidgloom","voidgloom","Voidgloom","Laser colour, the laser-phase timer and katana status.",DmIcons.EYE,List.of("lasers","laser-timer","katana")),
            new Group(S,"progress","slayerprogress","Progress and RNG","Slayer HUD, RNG goal and the 70% meter alert.",DmIcons.SPARK,List.of("slayer-progress","rng-goal","rng-alert")),
            single("slayer-profit"),single("drop-sounds"),single("dark-end"),single("ionic-slayer"),
            new Group(M,"corpse-group","corpses","Corpses","Corpse labels and the corpse profit tracker.",DmIcons.CUBE,List.of("corpses","corpse-profit")),
            single("fossil-profit"),
            new Group(M,"mining-reminders","miningreminders","Mining reminders","Lantern expiry and Rogue Sword in The End.",DmIcons.CLOCK,List.of("wisp","rogue")),
            new Group(M,"hollows","hollows","Hollows landmarks","Detection, which labels to show, and this lobby's records.",DmIcons.COMPASS,List.of("landmarks","landmark-types","survey")),
            single("fishing-helper"),single("fishing-profit"),single("rare-pulse"),
            new Group(E,"value","value","Item and storage value","Value tooltips, the breakdown panel and storage totals.",DmIcons.EYE,List.of("item-value","storage-value")),
            single("craft-flips"),single("profit-settings"),
            new Group(C,"abilities","abilities","Ability timers","Ragnarok cooldown and the Fire Veil display.",DmIcons.BLADE,List.of("ragnarok","fire-veil")),
            single("m7-arrows"),single("hurt-flash"),
            new Group(H,"chat-layout","chatlayout","Groups and compacting","Channel tabs, unread counts and repeated-message folding.",DmIcons.CHAT,List.of("chat-groups","chat-compact")),
            single("chat-highlights"),single("chat-copy"),
            new Group(H,"gifs-emoji","gifsemoji","GIFs and emoji","Saved GIFs with previews, and the emoji browser.",DmIcons.GRID,List.of("chat-gifs","emoji")),
            single("spotify-hud"),
            new Group(P,"spotify-group","spotifyaccount","Spotify account","Connection, playback status and party song sharing.",DmIcons.LINK,List.of("spotify-account","party-sharing")),
            single("inventory"),single("loadout-title"),single("title-font"),single("player-scale"),single("keybinds"),single("cursor"),single("tooltip-scroll"));
    }
    private static Group single(String id){var p=part(id);return new Group(p.category(),p.id(),p.cmd(),p.title(),p.description(),p.icon(),List.of(id));}
    static Part part(String id){for(var p:parts())if(p.id().equals(id))return p;throw new IllegalArgumentException(id);}

    /** Library cards built from {@link #groups()}. */
    static List<Feature> catalog(){
        var out=new ArrayList<Feature>();
        for(var g:groups()){
            if(g.parts().size()==1){var p=part(g.parts().get(0));out.add(new Feature(g.category(),p.id(),p.title(),p.description(),p.icon(),p.state(),p.toggle(),p.open(),p.available()));}
            else out.add(new Feature(g.category(),g.id(),g.title(),g.description(),g.icon(),null,null,()->openHub(g),null));
        }
        return List.copyOf(out);
    }
    /** Hub for a combined card: each part's switch and a link to its own menu. */
    static void openHub(Group g){
        FormPage.open(g.title(),g.description(),g.category(),(page,w,i)->{
            for(String id:g.parts()){
                var p=part(id);
                w.header(p.title());
                w.note(p.description());
                if(!p.usable()){w.note("§8Required mod is not installed.");continue;}
                if(p.state()!=null&&p.toggle()!=null)w.toggle("Enabled",null,p.state(),()->{p.toggle().run();page.refresh();});
                w.link("Open "+p.title(),null,null,p.open());
            }
            i.header("Commands");
            i.note("/dm "+g.cmd()+" gui opens this page.");
            for(String id:g.parts())i.note("/dm "+part(id).cmd()+" gui · "+part(id).title());
        });
    }

    /** Every individual feature, including command-only ones. */
    static List<Part> parts(){
        var f=new ArrayList<Part>();var s=Category.SLAYER;
        f.add(feature(s,"boss-title","Boss spawn title","BOSS SPAWNED and COCOON titles, size and position.",DmIcons.TARGET,SlayerSpawnTitle::enabled,SlayerSpawnTitle::toggle,SlayerSpawnTitle::openEditor));
        f.add(feature(s,"spawn-marker","Spawn ring and beacon","Marks each boss's spawn, even with particles off.",DmIcons.TARGET,SlayerSpawnMarker::enabled,SlayerSpawnMarker::toggle,SlayerSpawnMarker::open));
        f.add(feature(s,"drop-sounds","Rare drop sounds","Import your own audio for rare-drop alerts.",DmIcons.SOUND,RareDropSounds::enabled,RareDropSounds::toggle,RareDropSounds::open));
        f.add(feature(s,"katana","Katana ability","Held katana, your own Voidgloom and ability status.",DmIcons.BLADE,KatanaAbility::enabled,KatanaAbility::toggle,KatanaAbility::open));
        f.add(feature(s,"rng-alert","RNG 70% alert","The cat, boom and selected-item Slayer/Dungeon milestone.",DmIcons.SPARK,RngMilestoneAlerts::enabled,RngMilestoneAlerts::toggle,RngMilestoneAlerts::open));
        f.add(feature(s,"highlights","Slayer highlights","Boss outlines, fill, tracers and the boss HUD.",DmIcons.CUBE,SlayerVisuals::enabled,SlayerVisuals::toggle,SlayerVisuals::open));
        f.add(feature(s,"lasers","Voidgloom lasers","Adjust colour and thickness of your own T4 boss's lasers.",DmIcons.EYE,EmanLasers::enabled,EmanLasers::toggle,EmanLasers::open));
        f.add(feature(s,"laser-timer","Voidgloom laser timer","Small server-timed countdown for your own T4 laser phase.",DmIcons.CLOCK,VoidgloomLaserTimer::enabled,VoidgloomLaserTimer::toggle,VoidgloomLaserTimer::open));
        f.add(feature(s,"slayer-progress","Slayer progress HUD","XP, RNG, kills/hour, ETA and the routine-chat filter.",DmIcons.GRID,SlayerHud::hudEnabled,SlayerHud::toggleHud,SlayerHud::openEditor));
        f.add(feature(s,"slayer-profit","Slayer profit tracker","Drops, mob coins, spawn costs and profit per boss tier.",DmIcons.GRID,()->ProfitPages.enabled(ProfitTrackers.SLAYER),()->ProfitPages.toggle(ProfitTrackers.SLAYER),()->ProfitPages.open(ProfitTrackers.SLAYER,Category.SLAYER)));
        f.add(feature(s,"sven","T5 Sven solver","Possessed Alpha Chief outline and tracer.",DmIcons.TARGET,SvenSolver::enabled,SvenSolver::toggle,SvenSolver::open));
        f.add(page(s,"rng-goal","RNG goal","Remaining XP, bosses left and meter ETA.",DmIcons.SPARK,SlayerGoalTools::open));
        f.add(new Part(s,"ionic-slayer","Ionic Slayer helpers","Your installed Ionic helpers and their settings.",DmIcons.LINK,null,null,SlayerVisuals::openIonic,()->FabricLoader.getInstance().isModLoaded("ionic")));
        var m=Category.MINING;
        f.add(feature(m,"corpses","Corpse labels","Lapis, Tungsten, Umber and Vanguard highlights.",DmIcons.CUBE,CorpseEsp::enabled,CorpseEsp::toggle,CorpseEsp::open));
        f.add(feature(m,"corpse-profit","Corpse profit tracker","Mineshaft corpse loot, keys used and keys saved.",DmIcons.GRID,()->ProfitPages.enabled(ProfitTrackers.CORPSE),()->ProfitPages.toggle(ProfitTrackers.CORPSE),()->ProfitPages.open(ProfitTrackers.CORPSE,Category.MINING)));
        f.add(feature(m,"fossil-profit","Fossil Excavator profit","Excavation loot, scrap used, powder and fossil dust.",DmIcons.GRID,()->ProfitPages.enabled(ProfitTrackers.EXCAVATOR),()->ProfitPages.toggle(ProfitTrackers.EXCAVATOR),()->ProfitPages.open(ProfitTrackers.EXCAVATOR,Category.MINING)));
        f.add(feature(m,"trevor","Trevor rarity title","Focus lock animation with rarity and location.",DmIcons.TARGET,TrevorTitle::enabled,TrevorTitle::toggle,TrevorTitle::open));
        f.add(feature(m,"wisp","Lantern reminder","Expiry title and your chosen audio.",DmIcons.SPARK,WispLantern::enabled,WispLantern::toggle,WispLantern::open));
        f.add(feature(m,"rogue","Rogue Sword reminder","Ability-expiry reminder while mining in The End.",DmIcons.CLOCK,RogueReminder::enabled,RogueReminder::toggle,DmFeatureMenus::rogue));
        f.add(feature(m,"dark-end","Dark End","End-only terrain palette, compatible with your overlay.",DmIcons.CUBE,DarkEnd::enabled,DarkEnd::toggle,DmFeatureMenus::darkEnd));
        var h=Category.MINING;
        f.add(feature(h,"landmarks","Hollows landmarks","Detection, range, label style and through-wall settings.",DmIcons.COMPASS,HollowsStructures::enabled,()->HollowsStructures.enabled(!HollowsStructures.enabled()),DmFeatureMenus::hollows));
        f.add(page(h,"landmark-types","Landmark labels","Choose which structures are recorded and labelled.",DmIcons.EYE,DmFeatureMenus::landmarkTypes));
        f.add(page(h,"survey","Survey records","The landmarks discovered in this lobby.",DmIcons.GRID,DmFeatureMenus::survey));
        var fi=Category.FISHING;
        f.add(feature(fi,"fishing-helper","Fishing helper","Rod restoration, recast and ability controls.",DmIcons.FISH,FishingHelper::enabled,FishingHelper::toggle,FishingHelper::open));
        f.add(feature(fi,"fishing-profit","Fishing profit tracker","Catches, coins and drops valued at bazaar or BIN prices.",DmIcons.GRID,()->ProfitPages.enabled(ProfitTrackers.FISHING),()->ProfitPages.toggle(ProfitTrackers.FISHING),()->ProfitPages.open(ProfitTrackers.FISHING,Category.FISHING)));
        f.add(feature(fi,"rare-pulse","Rare sea-creature pulse","Vibrant screen-edge effects following RFU rare alerts.",DmIcons.SPARK,RareSeaPulse::enabled,RareSeaPulse::toggle,RareSeaPulse::open));
        var p=Category.SPOTIFY;
        f.add(feature(p,"spotify-hud","Song display","Fonts, gradients, synced lyrics, background, position and size.",DmIcons.MUSIC,SpotifyHud::enabled,SpotifyHud::toggle,SpotifyHud::openEditor));
        f.add(feature(p,"party-sharing","Party song sharing","Anyone in party chat can request your song with !cl.",DmIcons.CHAT,SpotifyMod::partySharing,SpotifyMod::togglePartySharing,DmFeatureMenus::partySharing));
        f.add(page(p,"spotify-account","Spotify connection","Connect your account, check status and playback.",DmIcons.LINK,DmFeatureMenus::spotify));
        var c=Category.CHAT;
        f.add(feature(c,"chat-groups","Chat groups","Channel tabs and unread counts.",DmIcons.CHAT,ChatTools::tabs,ChatTools::toggleTabs,ChatTools::openTabs));
        f.add(feature(c,"chat-compact","Chat compacting","Combine repeated messages into a single counted line.",DmIcons.GRID,ChatTools::compact,ChatTools::toggleCompact,ChatTools::openCompact));
        f.add(feature(c,"chat-highlights","Chat highlights","Names, keywords, colours and mention sounds.",DmIcons.EYE,ChatTools::highlights,ChatTools::toggleHighlights,ChatTools::openHighlights));
        f.add(feature(c,"chat-copy","Right-click copy","Right-click a chat message to copy it.",DmIcons.CHAT,ChatTools::copyEnabled,ChatTools::toggleCopy,ChatTools::openCopy));
        f.add(feature(c,"chat-gifs","Chat GIFs","Saved GIFs, import/export and hover previews.",DmIcons.GRID,ChatGifs::enabled,ChatGifs::toggle,ChatGifs::open));
        f.add(page(c,"emoji","Chat emoji","Browse and copy emoji shortcodes.",DmIcons.CHAT,ChatEmoji::open));
        var t=Category.GENERAL;
        f.add(feature(t,"item-value","Item value","Value tooltip and the breakdown panel beside inventories; drag to move it.",DmIcons.EYE,()->ProfitTrackers.settings().valueTooltip,()->{var st=ProfitTrackers.settings();st.valueTooltip=!st.valueTooltip;ProfitTrackers.save();},()->HudStudio.open(ProfitScreens.panelModel(),Category.ECONOMY)));
        f.add(feature(t,"craft-flips","Craft flips","Bazaar items worth more than their ingredients; also shown beside the bazaar.",DmIcons.SPARK,()->ProfitTrackers.settings().flipsHud,()->{var st=ProfitTrackers.settings();st.flipsHud=!st.flipsHud;ProfitTrackers.save();},()->CraftFlipsPage.open(Category.ECONOMY)));
        f.add(feature(t,"storage-value","Storage value","Total value and top items beside chests, backpacks, ender chest and vault.",DmIcons.GRID,()->ProfitTrackers.settings().chestValue,()->{var st=ProfitTrackers.settings();st.chestValue=!st.chestValue;ProfitTrackers.save();},()->HudStudio.open(ProfitScreens.panelModel(),Category.ECONOMY)));
        f.add(page(t,"hud-editor","Edit all HUDs","Every DM HUD on one screen: drag to move, scroll to resize. Also /dm gui.",DmIcons.GRID,HudEditor::open));
        f.add(page(t,"profit-settings","Profit tracker settings","Prices, 5M+ drop alerts, totem animation and SkyHanni import.",DmIcons.SPARK,()->ProfitPages.settings(Category.ECONOMY)));
        f.add(feature(t,"hurt-flash","Mob damage flash","Adjust mob hit-flash colour and strength.",DmIcons.EYE,HurtFlash::enabled,HurtFlash::toggle,HurtFlash::open));
        f.add(feature(t,"loadout-title","Loadout change title","Your confirmed equipped loadout, clearly displayed over menus.",DmIcons.TARGET,LoadoutTitle::enabled,LoadoutTitle::toggle,LoadoutTitle::open));
        f.add(feature(t,"inventory","Inventory HUD","Rounded slots, grid, hotbar and your background image.",DmIcons.GRID,InventoryHud::enabled,InventoryHud::toggle,InventoryHud::open));
        f.add(feature(t,"ragnarok","Ragnarok cooldown","Ability cooldown, readiness and HUD position.",DmIcons.BLADE,RagnarokHud::enabled,RagnarokHud::toggle,RagnarokHud::openEditor));
        f.add(feature(t,"fire-veil","Fire Veil display","Circle or wall effect, plus a plain-text timer.",DmIcons.SPARK,FireVeil::enabled,FireVeil::toggle,FireVeil::open));
        f.add(feature(t,"player-scale","Scale Me","Your own model size and matching name height.",DmIcons.CUBE,ScaleMe::enabled,ScaleMe::toggle,ScaleMe::open));
        f.add(feature(t,"cursor","No cursor reset","Keeps your cursor where it was when SkyBlock swaps one menu for another.",DmIcons.TARGET,CursorKeep::enabled,CursorKeep::toggle,CursorKeep::open));
        f.add(feature(t,"tooltip-scroll","Scrollable tooltips","Wheel moves item tooltips up and down, Ctrl + wheel zooms them.",DmIcons.EYE,TooltipScroll::enabled,TooltipScroll::toggle,TooltipScroll::open));
        f.add(feature(t,"keybinds","Command keybinds","Keyboard and mouse shortcuts scoped by island.",DmIcons.TOOLS,CommandBindings::enabled,CommandBindings::toggle,CommandBindings::open));
        f.add(page(t,"reminders","Personal reminders","Real-time reminders, up to six at once.",DmIcons.CLOCK,GeneralTools::open));
        f.add(page(t,"coordinates","Copy coordinates","Copy your current block coordinates locally.",DmIcons.COMPASS,DmFeatureMenus::coordinates));
        f.add(feature(t,"m7-arrows","M7 arrow summaries","Automatic aim selection and a target for the next summary.",DmIcons.TARGET,DragonTracker::enabled,DragonTracker::toggle,DragonTracker::openTargets));
        f.add(feature(t,"title-font","Title lettering","BDcraft lettering with refined bold and spacing.",DmIcons.FONT,TitleFonts::enabled,TitleFonts::toggle,DmFeatureMenus::titleFont));
        return List.copyOf(f);
    }
    static List<Feature> filter(List<Feature> source,Category category,String query){
        String q=query.strip().toLowerCase(Locale.ROOT);
        return source.stream().filter(f->q.isEmpty()?f.category==category:(f.title+" "+f.description+" "+f.category.title).toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    private static Category last=Category.SLAYER;
    private final List<Feature> all=catalog();
    private final List<AbstractWidget> cards=new ArrayList<>();
    private List<Feature> shown=List.of();
    private Category category;
    private String query="";
    private int contentTop,headerBottom;
    private final DmScrollMotion scroll=new DmScrollMotion();
    private boolean barDragging;
    private double barGrab;
    private EditBox search;
    private DmLibraryLayout.Grid grid;
    private DmHome(Category c){super(Component.literal("DM Feature Library"));category=c;}
    static void registerCommands(com.mojang.brigadier.CommandDispatcher<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> d){
        var dm=literal("dm").executes(c->{open();return 1;})
            .then(literal("gui").executes(c->{HudEditor.open();return 1;}))
            .then(literal("slayer").executes(c->{SlayerProfitPage.open();return 1;})
                .then(literal("profit").executes(c->{SlayerProfitPage.open();return 1;}))
                .then(literal("luck").executes(c->{SlayerLuckPage.open();return 1;})));
        // /dm <name> gui opens just that feature's (or combined card's) menu; Escape closes it.
        var names=new HashSet<String>(Set.of("gui","slayer"));
        for(var part:parts()){
            if(!names.add(part.cmd()))continue;
            Runnable gui=()->openOnly(part.open());
            Runnable bare=part.id().equals("coordinates")?GeneralTools::copyCoordinates:gui;
            dm.then(literal(part.cmd()).executes(c->{bare.run();return 1;}).then(literal("gui").executes(c->{gui.run();return 1;})));
        }
        for(var g:groups()){
            if(g.parts().size()<2||!names.add(g.cmd()))continue;
            Runnable gui=()->openOnly(()->openHub(g));
            dm.then(literal(g.cmd()).executes(c->{gui.run();return 1;}).then(literal("gui").executes(c->{gui.run();return 1;})));
        }
        d.register(dm);
        d.register(literal("currentsong").executes(c->{SpotifyMod.menuCurrentSong();return 1;}));
    }
    /** Opens one menu on its own after the chat screen closes: no library tabs, and Escape returns to the game. */
    static void openOnly(Runnable open){var mc=Minecraft.getInstance();mc.schedule(()->{DmStudio.nextStandalone();open.run();});}
    static void initialize(){ClientCommandRegistrationCallback.EVENT.register((d,r)->registerCommands(d));}
    static void open(){open(last);}
    static void open(String name){for(var c:Category.values())if(c.name().equalsIgnoreCase(name)){open(c);return;}open();}
    static void open(Category c){last=c==null?last:c;Minecraft.getInstance().schedule(()->Minecraft.getInstance().gui.setScreen(new DmHome(last)));}
    static void openNow(Category c){if(c!=null)last=c;Minecraft.getInstance().gui.setScreen(new DmHome(last));}
    Category category(){return query.isEmpty()?category:null;}
    String categoryTitle(){return query.isEmpty()?category.title:"Search";}
    void show(Category next){category=last=next;scroll.jump(0);query="";if(search!=null)search.setValue("");}

    /** The centred window this library draws in (absolute screen coordinates). */
    private DmLibraryLayout.Rect win=new DmLibraryLayout.Rect(0,0,1,1);
    @Override protected void init(){
        win=DmLibraryLayout.window(width,height);
        int fx=win.x(),fy=win.y(),fw=win.w();
        boolean narrow=fw<420&&win.h()>=230;headerBottom=fy+(narrow?57:34);
        if(search==null){search=new EditBox(font,0,0,10,10,Component.literal("Find a DM feature"));search.setBordered(false);search.setTextColor(DmUi.TEXT);search.setHint(Component.literal("Find any feature...").withColor(DmUi.MUTED));search.setMaxLength(64);search.setValue(query);search.setResponder(s->{query=s.strip();scroll.jump(0);layoutCards();});}
        int sw=narrow?fw-30:Math.min(184,Math.max(110,fw/3));
        search.setX(narrow?fx+14:fx+fw-sw-36-62);search.setY(fy+(narrow?39:13));search.setWidth(sw);addRenderableWidget(search);
        addRenderableWidget(DmUi.Button.icon(fx+fw-25,fy+8,18,18,"x","Close DM",DmUi.Kind.GHOST,this::onClose));
        addRenderableWidget(new DmUi.Button(fx+fw-25-62,fy+8,58,18,"HUDs",DmUi.Kind.GHOST,HudEditor::open));
        var cats=Category.values();var tabs=DmLibraryLayout.tabs(fx,fw,headerBottom+3,Arrays.stream(cats).mapToInt(c->font.width(c.title)).toArray());
        for(int i=0;i<cats.length;i++){var c=cats[i];var r=tabs.items().get(i);addRenderableWidget(new CategoryTab(r,c,()->query.isEmpty()&&category==c,()->{show(c);rebuildWidgets();}));}
        headerBottom=tabs.bottom()+5;contentTop=headerBottom+35;
        layoutCards();
    }
    private void layoutCards(){
        if(getFocused() instanceof FeatureCard||getFocused() instanceof FeatureToggle)super.setFocused(null);
        for(var card:cards)removeWidget(card);cards.clear();
        shown=filter(all,category,query);grid=DmLibraryLayout.cards(win,contentTop,shown.size(),(int)Math.round(scroll.position()));
        scroll.limit(grid.maxScroll());grid=DmLibraryLayout.cards(win,contentTop,shown.size(),(int)Math.round(scroll.position()));
        for(int index=0;index<shown.size();index++){
            var f=shown.get(index);var r=grid.card(index);var toggle=f.toggle==null?null:DmLibraryLayout.toggle(r);
            var card=new FeatureCard(index,r,toggle,f);cards.add(addRenderableWidget(card));
            if(toggle!=null){var b=new FeatureToggle(index,toggle,f);cards.add(addRenderableWidget(b));}
        }
    }
    private void positionCards(){
        if(grid==null)return;
        int pixel=(int)Math.round(scroll.position());if(pixel==grid.scroll())return;
        grid=DmLibraryLayout.cards(win,contentTop,shown.size(),pixel);
        for(var widget:cards){
            if(widget instanceof FeatureCard card){var r=grid.card(card.index);card.rect=r;card.toggle=card.f.toggle==null?null:DmLibraryLayout.toggle(r);card.setX(r.x());card.setY(r.y());}
            else if(widget instanceof FeatureToggle toggle){var r=DmLibraryLayout.toggle(grid.card(toggle.index));toggle.setX(r.x());toggle.setY(r.y());}
        }
    }
    private void clipCards(GuiGraphicsExtractor g){var r=grid.area();g.enableScissor(r.x(),r.y(),r.right(),r.bottom());}
    private boolean intersects(DmLibraryLayout.Rect rect){var r=grid.area().intersect(rect);return r.w()>0&&r.h()>0;}
    private final class FeatureCard extends DmUi.Control {
        final int index;final Feature f;DmLibraryLayout.Rect rect,toggle;final List<FormattedCharSequence> title,description;
        FeatureCard(int index,DmLibraryLayout.Rect r,DmLibraryLayout.Rect toggle,Feature f){
            super(r.x(),r.y(),r.w(),r.h(),Component.literal("Open "+f.title+" settings"));this.index=index;rect=r;this.toggle=toggle;this.f=f;active=f.usable();
            title=font.split(Component.literal(f.title).withStyle(s->s.withBold(true)),Math.max(20,r.w()-22));
            description=font.split(Component.literal(active?f.description:"Required mod is not installed."),Math.max(20,r.w()-22));
        }
        @Override public boolean isMouseOver(double x,double y){return super.isMouseOver(x,y)&&DmLibraryLayout.hit(grid.area(),rect,toggle,x,y)==DmLibraryLayout.Hit.CARD;}
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){return grid.area().contains(e.x(),e.y())&&super.mouseClicked(e,twice);}
        @Override void press(){scroll.jump(grid.scroll());if(f.open!=null)f.open.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            if(!intersects(rect))return;clipCards(g);
            try{drawCard(g,mx,my,delta);}finally{g.disableScissor();}
        }
        private void drawCard(GuiGraphicsExtractor g,int mx,int my,float delta){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();boolean on=f.state!=null&&f.state.getAsBoolean();
            DmUi.round(g,x,y,w,h,hot()?DmUi.RAISED:DmUi.PANEL);DmUi.roundOutline(g,x,y,w,h,hot()?DmUi.ACCENT:on?DmUi.ACCENT_LINE:DmUi.LINE);
            g.enableScissor(x+1,y+1,x+w-1,y+h-1);
            if(h>=64){int tile=h<95?19:23,top=h<95?7:9;DmUi.round(g,x+10,y+top,tile,tile,DmUi.PINK_WASH);f.icon.draw(g,x+13,y+top+3,tile-6);}
            int ty=y+(h<64?6:h<95?27:39),maxTitle=Math.min(h<64?1:2,title.size());
            for(int i=0;i<maxTitle;i++)g.text(font,title.get(i),x+11,ty+i*10,active?DmUi.TEXT:DmUi.FAINT,false);
            int dy=ty+maxTitle*10+3,limit=y+h-29,maxDescription=h<95?1:2;
            for(int i=0;i<Math.min(maxDescription,description.size())&&dy+i*10+9<=limit;i++)g.text(font,description.get(i),x+11,dy+i*10,DmUi.MUTED,false);
            if(h>=64)g.fill(x+10,y+h-29,x+w-10,y+h-28,DmUi.LINE_SOFT);DmIcons.ARROW.draw(g,x+10,y+h-20,12);
            if(f.state!=null){String status=on?"On":"Off";DmUi.text(g,status,x+w-44-font.width(status),y+h-20,DmUi.MUTED);}
            if(on){int mid=x+w/2;g.fill(x+10,y+h-2,mid,y+h-1,DmUi.ACCENT);g.fill(mid,y+h-2,x+w-10,y+h-1,DmUi.CYAN);}
            g.disableScissor();
        }
    }
    private final class FeatureToggle extends DmUi.Toggle {
        final int index;
        FeatureToggle(int index,DmLibraryLayout.Rect r,Feature f){super(r.x(),r.y(),f.state,()->f.toggle.run(),f.title);this.index=index;active=f.usable();}
        @Override public boolean isMouseOver(double x,double y){return grid.area().contains(x,y)&&super.isMouseOver(x,y);}
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){return grid.area().contains(e.x(),e.y())&&super.mouseClicked(e,twice);}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            if(!intersects(new DmLibraryLayout.Rect(getX(),getY(),getWidth(),getHeight())))return;
            clipCards(g);try{super.extractWidgetRenderState(g,mx,my,delta);}finally{g.disableScissor();}
        }
    }
    @Override public void setFocused(GuiEventListener child){
        super.setFocused(child);if(grid==null)return;
        int index=child instanceof FeatureCard card?card.index:child instanceof FeatureToggle toggle?toggle.index:-1;
        if(index<0)return;
        var r=child instanceof FeatureToggle?DmLibraryLayout.toggle(grid.card(index)):grid.card(index);
        double next=DmScrollMotion.reveal(scroll.position(),r.y()-grid.area().y()+grid.scroll(),r.h(),grid.area().h());
        if(next!=scroll.position()){scroll.jump(next);positionCards();}
    }
    static final class CategoryTab extends DmUi.Control {
        final Category c;final BooleanSupplier selected;final Runnable action;
        CategoryTab(DmLibraryLayout.Rect r,Category c,BooleanSupplier selected,Runnable action){super(r.x(),r.y(),r.w(),r.h(),Component.literal(c.title));this.c=c;this.selected=selected;this.action=action;}
        @Override void press(){action.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            boolean on=selected.getAsBoolean();if(on||hot()){DmUi.round(g,getX(),getY(),getWidth(),getHeight(),on?DmUi.PINK_WASH:DmUi.RAISED);if(on)DmUi.roundOutline(g,getX(),getY(),getWidth(),getHeight(),DmUi.ACCENT_LINE);}
            c.icon.draw(g,getX()+6,getY()+5,10);DmUi.text(g,c.title,getX()+20,getY()+6,on?DmUi.ACCENT:DmUi.MUTED);
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        scroll.advance(System.nanoTime());positionCards();
        int fx=win.x(),fy=win.y(),fw=win.w(),right=win.right(),bottom=win.bottom();
        DmUi.window(g,width,height,win);
        DmUi.round(g,fx+10,fy+7,23,23,DmUi.PINK_WASH);DmUi.bold(g,"DM",fx+14,fy+14,DmUi.ACCENT);
        int titleRoom=Math.max(0,(search.getY()>fy+20?right-30-62:search.getX()-8)-fx-40);// search sits beside the title unless narrow
        DmUi.bold(g,DmUi.fit("Feature Library",titleRoom),fx+40,fy+10,DmUi.TEXT);DmUi.text(g,DmUi.fit("Your SkyBlock toolkit.",titleRoom),fx+40,fy+22,DmUi.MUTED);DmUi.fieldBackground(g,search,true);
        g.fill(fx+1,headerBottom,right-1,headerBottom+1,DmUi.LINE);
        int left=grid==null?fx+12:grid.area().x();DmUi.bold(g,query.isEmpty()?category.title:"Search results",left,headerBottom+9,DmUi.TEXT);
        String sub=query.isEmpty()?category.summary:shown.size()+" matching features";DmUi.text(g,DmUi.fit(sub,right-left-(left-fx)),left,headerBottom+22,DmUi.MUTED);
        if(shown.isEmpty())DmUi.text(g,"No matching features. Try another word.",left,contentTop+14,DmUi.MUTED);
        boolean overflow=grid!=null&&grid.maxScroll()>0;
        if(overflow){
            int track=grid.area().h(),bar=scrollbarHeight(),top=scrollbarTop();
            g.fill(right-8,grid.area().y(),right-4,grid.area().bottom(),DmUi.LINE);
            g.fill(right-8,top,right-4,top+bar,DmUi.CYAN);
        }
        DmUi.text(g,overflow?(grid.scroll()<grid.maxScroll()?"Scroll for more ↓":"Scroll back ↑"):"DM / Personal settings",left,bottom-13,overflow?DmUi.CYAN:DmUi.FAINT);
        if(fw>=480){
            String footer=overflow?"Rows "+(grid.first()/grid.columns()+1)+"–"+Math.min(grid.totalRows(),(grid.first()+grid.visible()+grid.columns()-1)/grid.columns())+" of "+grid.totalRows():"Click a card to open settings";
            DmUi.text(g,footer,right-(left-fx)-font.width(footer),bottom-13,DmUi.MUTED);
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(grid!=null&&grid.area().contains(x,y)&&vertical!=0){
            if(getFocused() instanceof FeatureCard||getFocused() instanceof FeatureToggle)super.setFocused(null);
            scroll.wheel(vertical);return true;
        }
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    private int scrollbarHeight(){return Math.min(grid.area().h(),Math.max(10,(int)((long)grid.area().h()*grid.area().h()/Math.max(1,grid.contentHeight()))));}
    private int scrollbarTop(){return grid.area().y()+(int)Math.round((grid.area().h()-scrollbarHeight())*scroll.position()/Math.max(1,grid.maxScroll()));}
    private void dragScrollbar(double y){scroll.jump((y-grid.area().y()-barGrab)*grid.maxScroll()/Math.max(1,grid.area().h()-scrollbarHeight()));positionCards();}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(e.button()==InputConstants.MOUSE_BUTTON_LEFT&&grid!=null&&grid.maxScroll()>0&&e.x()>=Math.max(win.right()-10,grid.area().right())&&e.x()<win.right()-2&&e.y()>=grid.area().y()&&e.y()<grid.area().bottom()){
            if(getFocused() instanceof FeatureCard||getFocused() instanceof FeatureToggle)super.setFocused(null);
            int top=scrollbarTop();barGrab=e.y()>=top&&e.y()<top+scrollbarHeight()?e.y()-top:scrollbarHeight()/2d;
            barDragging=true;dragScrollbar(e.y());return true;
        }
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(barDragging&&e.button()==InputConstants.MOUSE_BUTTON_LEFT){dragScrollbar(e.y());return true;}return super.mouseDragged(e,dx,dy);}
    @Override public boolean mouseReleased(MouseButtonEvent e){if(barDragging){barDragging=false;return true;}return super.mouseReleased(e);}
    @Override public void onClose(){Minecraft.getInstance().gui.setScreen(null);}
    /** Replaces vanilla's menu background: {@link DmUi#window} dims the game in a single fill. */
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){}
    @Override public boolean isPauseScreen(){return false;}
}
