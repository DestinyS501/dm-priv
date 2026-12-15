package dev.dm.spotify;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

/**
 * The single DM settings screen: category sidebar with search, one row per setting, and a
 * miniature live preview for HUD elements. Plain fills and vanilla widgets only; no blur pass,
 * no animation, no per-frame allocation beyond the visible rows. Every row calls the feature's
 * own existing setter, so saved files and their formats are unchanged.
 */
public final class DmHome extends Screen {
    // Shared DM look (charcoal + hot pink); geometry matches the studio pages so navigation does not jump.
    private static final int WHITE=DmUi.TEXT,ACCENT=DmUi.PINK,GREEN=DmUi.OK,MUTED=DmUi.MUTED,FAINT=DmUi.FAINT;
    private static final int PANEL=DmUi.BG,SIDE=DmUi.SIDE,LINE=DmUi.LINE_SOFT,SELECT=DmUi.PINK_WASH,HOVER=0x12FFFFFF;
    private static final int ROW_H=30,SIDE_W=DmStudio.NAV_W,CAT_H=18,CAT_TOP=DmStudio.HEADER_H+22;

    enum Category {
        MINING("Mining","Corpses, Trevor and Hollows"),HOLLOWS("Hollows","Crystal Hollows landmarks"),SLAYER("Slayer","Titles, markers and progress"),
        FISHING("Fishing","Rare sea creatures and catch effects"),HUDS("HUDs","Move, resize and preview"),SPOTIFY("Spotify","Song HUD and account"),CHAT("Chat","Groups, compacting and highlights"),TOOLS("Tools","Reminders and utilities"),LINKS("Other mods","DM-Sky and Ionic");
        final String title,summary;
        Category(String title,String summary){this.title=title;this.summary=summary;}
    }
    record Slider(double min,double max,double step,String unit,DoubleSupplier get,DoubleConsumer set) {}
    /** One setting. Any control may be absent. {@code preview} draws at full-screen coordinates. */
    record Row(Category category,String label,String help,BooleanSupplier state,Runnable toggle,String actionLabel,Runnable action,Slider slider,Consumer<GuiGraphicsExtractor> preview,BooleanSupplier available,int color) {
        Row(Category category,String label,String help,BooleanSupplier state,Runnable toggle,String actionLabel,Runnable action,Slider slider,Consumer<GuiGraphicsExtractor> preview,BooleanSupplier available){
            this(category,label,help,state,toggle,actionLabel,action,slider,preview,available,0);
        }
        boolean usable(){return available==null||available.getAsBoolean();}
    }
    /** Marks where this lobby's Hollows records are listed. */
    private static final String RECORDS="Recorded this lobby";
    private static Row toggle(Category c,String label,String help,BooleanSupplier state,Runnable toggle){return new Row(c,label,help,state,toggle,null,null,null,null,null);}
    private static Row action(Category c,String label,String help,String button,Runnable action){return new Row(c,label,help,null,null,button,action,null,null,null);}
    private static Row both(Category c,String label,String help,BooleanSupplier state,Runnable toggle,String button,Runnable action){return new Row(c,label,help,state,toggle,button,action,null,null,null);}
    private static Row slider(Category c,String label,String help,Slider slider){return new Row(c,label,help,null,null,null,null,slider,null,null);}
    private static Row note(Category c,String label,String help){return new Row(c,label,help,null,null,null,null,null,null,null);}
    private static Row hud(String label,String help,BooleanSupplier state,Runnable toggle,Runnable edit,Consumer<GuiGraphicsExtractor> preview){return new Row(Category.HUDS,label,help,state,toggle,"Edit",edit,null,preview,null);}

    private static List<Row> rows(){
        var rows=new ArrayList<Row>();
        rows.add(both(Category.TOOLS,"RNG 70% meme alert","Slayer and Dungeon meters, automatic progress tracking and preview.",RngMilestoneAlerts::enabled,RngMilestoneAlerts::toggle,"Options",RngMilestoneAlerts::open));
        rows.add(both(Category.TOOLS,"Rare drop sounds","Your custom audio for SkyHanni tracker rare-drop titles.",RareDropSounds::enabled,RareDropSounds::toggle,"Options",RareDropSounds::open));
        var M=Category.MINING;
        rows.add(toggle(M,"Dark End","End-only terrain palette. Requires the DM Dark End resource overlay.",DarkEnd::enabled,DarkEnd::toggle));
        rows.add(both(M,"Corpse labels","Lapis, Tungsten, Umber and Vanguard tags in Mineshafts.",CorpseEsp::enabled,CorpseEsp::toggle,"Options",CorpseEsp::open));
        rows.add(both(M,"Trevor rarity title","Rarity in Trevor's colour with the Focus lock animation.",TrevorTitle::enabled,TrevorTitle::toggle,"Edit",TrevorTitle::open));
        rows.add(both(M,"Hollows landmarks","Loaded terrain scanning with NPC and visited-area backup.",HollowsStructures::enabled,()->HollowsStructures.enabled(!HollowsStructures.enabled()),"Settings",()->open(Category.HOLLOWS)));

        var H=Category.HOLLOWS;
        rows.add(toggle(H,"Hollows landmarks","Terrain patterns, NPC sightings and visited areas in this lobby.",HollowsStructures::enabled,()->HollowsStructures.enabled(!HollowsStructures.enabled())));
        rows.add(toggle(H,"Through walls","Show discovered landmark labels and outlines through terrain.",HollowsStructures::throughWalls,()->HollowsStructures.throughWalls(!HollowsStructures.throughWalls())));
        rows.add(both(H,"Loaded terrain scan","Automatically checks received terrain; NPC and area detection stay active.",HollowsStructures::blockScan,()->HollowsStructures.blockScan(!HollowsStructures.blockScan()),"Rescan",HollowsStructures::rescan));
        rows.add(slider(H,"Label size","Size of landmark labels.",new Slider(.75,2.5,.05,"%",()->HollowsStructures.scale(),HollowsStructures::scale)));
        rows.add(slider(H,"Visible range","Labels further away than this are not drawn.",new Slider(50,1200,10,"m",HollowsStructures::range,HollowsStructures::range)));
        rows.add(toggle(H,"Anchor outline","Small outline at each recorded point.",HollowsStructures::outline,()->HollowsStructures.outline(!HollowsStructures.outline())));
        rows.add(toggle(H,"Dark label backing","Dark background behind each label.",HollowsStructures::background,()->HollowsStructures.background(!HollowsStructures.background())));
        rows.add(note(H,"About these records","(scan) = terrain pattern; (room) = Corleone room; (heard) = dialogue without coordinates."));
        rows.add(action(H,RECORDS,"Landmarks and visited regions are listed below.","Clear",HollowsStructures::resetSurvey));
        rows.add(note(H,"Landmark labels","Choose which landmarks are recorded and labelled."));
        for(var kind:HollowsLandmark.values())rows.add(toggle(H,kind.title,landmarkHelp(kind),()->HollowsStructures.shown(kind),()->HollowsStructures.shown(kind,!HollowsStructures.shown(kind))));

        rows.add(both(Category.MINING,"Will-o'-wisp reminder","Title when the last nearby wisp expires; server countdown, no placement automation.",WispLantern::enabled,WispLantern::toggle,"Edit",WispLantern::open));
        var S=Category.SLAYER;
        rows.add(both(S,"Auto katana","Soulcry two ticks after drawing; only your own live Voidgloom.",KatanaAbility::enabled,KatanaAbility::toggle,"Edit",KatanaAbility::open));
        rows.add(both(S,"Voidgloom lasers","Bright, adjustable colour for your own T4 boss’s lasers.",EmanLasers::enabled,EmanLasers::toggle,"Options",EmanLasers::open));
        rows.add(both(S,"Eman double-skip helper","Rag → FT → Duplex → Crimson + Gdrag; your own T4 boss.",EmanSkip::enabled,EmanSkip::toggle,"Edit",EmanSkip::open));
        rows.add(both(S,"Boss title","BOSS SPAWNED and COCOON titles.",SlayerSpawnTitle::enabled,SlayerSpawnTitle::toggle,"Edit",SlayerSpawnTitle::openEditor));
        rows.add(slider(S,"Boss title time","How long each new boss's title stays up.",new Slider(.5,10,.1,"s",SlayerSpawnTitle::duration,SlayerSpawnTitle::duration)));
        rows.add(both(S,"Spawn ring and beacon","Marks where your boss spawned.",SlayerSpawnMarker::enabled,SlayerSpawnMarker::toggle,"Options",SlayerSpawnMarker::open));
        rows.add(slider(S,"Spawn marker time","How long each new boss's ring and beacon stay up.",new Slider(.5,10,.1,"s",SlayerSpawnMarker::duration,SlayerSpawnMarker::duration)));
        rows.add(action(S,"Try the spawn marker","Shows the ring and beacon in front of you for 5 seconds.","Preview",()->{SlayerSpawnMarker.preview();Minecraft.getInstance().gui.setScreen(null);}));
        rows.add(both(S,"Progress HUD","XP, RNG meter, kills per hour and ETA columns.",SlayerHud::hudEnabled,SlayerHud::toggleHud,"Edit",SlayerHud::openEditor));
        rows.add(toggle(S,"Slayer chat filter","Hides the routine Slayer chat lines the HUD replaces.",SlayerHud::chatFilter,SlayerHud::toggleChatFilter));
        rows.add(both(S,"RNG 70% meme alert","One-time image, title and boom for selected Slayer/Dungeon meters.",RngMilestoneAlerts::enabled,RngMilestoneAlerts::toggle,"Options",RngMilestoneAlerts::open));
        rows.add(action(S,"RNG goal","Remaining XP, bosses left and meter ETA.","Open",SlayerGoalTools::open));
        rows.add(both(S,"T5 Sven solver","Possessed Alpha Chief outline and tracer, adapted from CaribouStonks.",SvenSolver::enabled,SvenSolver::toggle,"Options",SvenSolver::open));
        rows.add(both(S,"Highlights","Boss, miniboss and demon outlines, tracers and boss HUD.",SlayerVisuals::enabled,SlayerVisuals::toggle,"Options",SlayerVisuals::open));
        rows.add(new Row(S,"Ionic Slayer helpers","The installed Ionic helpers and their saved settings.",null,null,"Open",SlayerVisuals::openIonic,null,null,()->FabricLoader.getInstance().isModLoaded("ionic")));

        rows.add(toggle(Category.HUDS,"Refined title lettering","Keeps BDcraft/resource-pack lettering, with lighter synthetic bold and matching spacing on alerts.",TitleFonts::enabled,TitleFonts::toggle));
        rows.add(hud("Spotify song","Font, gradient, background and position.",SpotifyHud::enabled,SpotifyHud::toggle,SpotifyHud::openEditor,SpotifyHud::preview));
        rows.add(hud("Katana ability status","Confirmed activation, cooldown and pending use.",KatanaAbility::enabled,KatanaAbility::toggle,KatanaAbility::open,KatanaAbility::preview));
        rows.add(hud("Eman double-skip prompts","Laser-synced instructions, position and timing.",EmanSkip::enabled,EmanSkip::toggle,EmanSkip::open,EmanSkip::preview));
        rows.add(hud("Lantern expiry title","Will-o'-wisp reminder, SCT-style size.",WispLantern::enabled,WispLantern::toggle,WispLantern::open,WispLantern::preview));
        rows.add(hud("Inventory","Grid, hotbar, transparency and image.",InventoryHud::enabled,InventoryHud::toggle,InventoryHud::openEditor,InventoryHud::preview));
        rows.add(hud("Ragnarok Axe cooldown","Confirmed-use countdown, READY status and progress bar.",RagnarokHud::enabled,RagnarokHud::toggle,RagnarokHud::openEditor,RagnarokHud::preview));
        rows.add(hud("Fire Veil timer","Small plain-text duration countdown, without a background.",FireVeil::enabled,FireVeil::toggle,FireVeil::openEditor,FireVeil::preview));
        rows.add(hud("Trevor title","Rarity title and location subtitle.",TrevorTitle::enabled,TrevorTitle::toggle,TrevorTitle::open,TrevorTitle::preview));
        rows.add(hud("Boss title","BOSS SPAWNED title.",SlayerSpawnTitle::enabled,SlayerSpawnTitle::toggle,SlayerSpawnTitle::openEditor,g->SlayerSpawnTitle.preview(g,false)));
        rows.add(hud("Cocoon title","COCOON title, same position as the boss title.",SlayerSpawnTitle::enabled,SlayerSpawnTitle::toggle,SlayerSpawnTitle::openEditor,g->SlayerSpawnTitle.preview(g,true)));
        rows.add(hud("Slayer progress","XP and RNG columns.",SlayerHud::hudEnabled,SlayerHud::toggleHud,SlayerHud::openEditor,SlayerHud::preview));

        var P=Category.SPOTIFY;
        rows.add(both(P,"Song HUD","Font, gradient, background and position.",SpotifyHud::enabled,SpotifyHud::toggle,"Edit",SpotifyHud::openEditor));
        rows.add(action(P,"Current song","Shows your current Spotify song in chat, only to you.","Show",()->{SpotifyMod.menuCurrentSong();Minecraft.getInstance().gui.setScreen(null);}));
        rows.add(action(P,"Next song","Set a shortcut in Options → Controls → Key Binds → DM Spotify.","Skip",()->{
            SpotifyMod.menuNextSong();
            Minecraft.getInstance().gui.setScreen(null);
        }));
        rows.add(toggle(P,"Share in party","Any party member can type !cl; DM users with sharing enabled reply with their own song.",SpotifyMod::partySharing,SpotifyMod::togglePartySharing));
        rows.add(action(P,"Connection status","Checks whether Spotify is linked.","Check",SpotifyMod::menuStatus));
        rows.add(action(P,"Link Spotify","Enter your developer app Client ID and connect your account.","Link",SpotifyMod::menuLink));
        rows.add(action(P,"Unlink Spotify","Removes the saved Spotify connection. Click twice.","Unlink",null));

        var T=Category.TOOLS;
        rows.add(both(Category.CHAT,"Chat groups","Channel tabs above the chat input, with unread counts.",ChatTools::tabs,ChatTools::toggleTabs,"Options",ChatTools::openTabs));
        rows.add(both(Category.CHAT,"Chat compacting","Stack repeated messages into a single counted line.",ChatTools::compact,ChatTools::toggleCompact,"Options",ChatTools::openCompact));
        rows.add(both(Category.CHAT,"Chat highlights","Your name, custom keywords, colour and an optional mention sound.",ChatTools::highlights,ChatTools::toggleHighlights,"Options",ChatTools::openHighlights));
        rows.add(both(Category.CHAT,"Chat GIFs","Favorites, import/export and hover previews.",ChatGifs::enabled,ChatGifs::toggle,"Open",ChatGifs::open));
        rows.add(action(Category.CHAT,"Chat emoji","Browse and copy chat emoji shortcodes.","Open",ChatEmoji::open));
        rows.add(both(T,"Command keybinds","Your own keyboard and mouse shortcuts; one command per press.",CommandBindings::enabled,CommandBindings::toggle,"Open",CommandBindings::open));
        rows.add(both(T,"Ragnarok Axe cooldown","20-second countdown from your server ability cue.",RagnarokHud::enabled,RagnarokHud::toggle,"Edit",RagnarokHud::openEditor));
        rows.add(both(Category.FISHING,"Fishing helper","Auto pull, recast and ability use with rod restoration.",FishingHelper::enabled,FishingHelper::toggle,"Options",FishingHelper::open));
        rows.add(both(Category.FISHING,"Rare sea-creature pulse","Narrow cyan or orange screen-edge pulse, following RFU rare alerts.",RareSeaPulse::enabled,RareSeaPulse::toggle,"Options",RareSeaPulse::open));
        rows.add(both(T,"Fire Veil display","Circle or wireframe wall, with a small plain-text duration timer.",FireVeil::enabled,FireVeil::toggle,"Options",FireVeil::open));
        rows.add(both(T,"Scale Me","Resize only your own model; your name follows its height.",ScaleMe::enabled,ScaleMe::toggle,"Options",ScaleMe::open));
        rows.add(both(T,"Chat GIFs","Favorites, import/export and hover previews.",ChatGifs::enabled,ChatGifs::toggle,"Open",ChatGifs::open));
        rows.add(action(T,"Chat emoji","Browse and copy chat emoji shortcodes.","Open",ChatEmoji::open));
        rows.add(action(T,"Personal reminders","Real-time reminders, up to six at once.","Open",GeneralTools::open));
        rows.add(action(T,"Copy coordinates","Copies your block coordinates. Sends nothing.","Copy",GeneralTools::copyCoordinates));
        rows.add(both(T,"Rogue Sword reminder","Current expiry estimate in The End.",RogueReminder::enabled,RogueReminder::toggle,"Status",()->DmChat.send(RogueReminder.status())));
        rows.add(action(T,"Inventory HUD","Layout, hotbar, counts and transparency.","Options",InventoryHud::open));
        rows.add(action(T,"Inventory image","Picture behind the inventory grid.","Options",InventoryHud::openImage));
        rows.add(both(T,"M7 arrow summaries","Automatic aim selection, or choose a dragon for the next summary.",DragonTracker::enabled,DragonTracker::toggle,"Choose",DragonTracker::openTargets));

        var L=Category.LINKS;
        rows.add(new Row(L,"DM-Sky","Opens the separate DM-Sky mod's settings.",null,null,"Open",DmHome::openSky,null,null,()->FabricLoader.getInstance().isModLoaded("dm_sky")));
        rows.add(new Row(L,"Ionic Slayer helpers","Ionic's own Slayer helpers, through DM.",null,null,"Open",SlayerVisuals::openIonic,null,null,()->FabricLoader.getInstance().isModLoaded("ionic")));
        return rows;
    }
    private static String landmarkHelp(HollowsLandmark kind){
        return switch(kind){
            case NUCLEUS->"Fixed, publicly known position.";
            case GROTTO->"Each Fairy Grotto area you visit.";
            case CORLEONE->"A scanned room, refined when you see Boss Corleone himself.";
            case DRAGON->"Dragon's Lair block pattern, Golden Dragon sighting or visited area.";
            default->"A loaded terrain pattern, its NPC seen in person, or a visited area.";
        };
    }
    private static void openSky(){
        try{var m=Class.forName("dev.dm.sky.SkyMod").getDeclaredMethod("open");m.setAccessible(true);m.invoke(null);}
        catch(ReflectiveOperationException|RuntimeException e){DmChat.send("Use /dmsky to open sky settings.");}
    }

    private static Category last=Category.MINING;
    private final List<Row> all=rows();
    private final List<AbstractWidget> rowWidgets=new ArrayList<>();
    private Category category;
    private String query="";
    private int scroll;
    private Row selected;
    private EditBox search;
    private long unlinkUntil;
    private DmHome(Category category){super(Component.literal("DM"));this.category=category;refreshRecords();}

    static void registerCommands(com.mojang.brigadier.CommandDispatcher<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> dispatcher){
        dispatcher.register(literal("dm").executes(c->{open();return 1;}));
        dispatcher.register(literal("currentsong").executes(c->{SpotifyMod.menuCurrentSong();return 1;}));
    }
    static void initialize(){ClientCommandRegistrationCallback.EVENT.register((d,r)->registerCommands(d));}
    static void open(){open(last);}
    static void open(String name){for(var c:Category.values())if(c.name().equalsIgnoreCase(name)){open(c);return;}open();}
    static void open(Category category){last=category;Minecraft.getInstance().schedule(()->Minecraft.getInstance().gui.setScreen(new DmHome(category)));}
    /** Immediate variant for DM pages that are already on the client thread. */
    static void openNow(Category category){if(category!=null)last=category;Minecraft.getInstance().gui.setScreen(new DmHome(category==null?last:category));}
    Category category(){return query.isEmpty()?category:null;}
    String categoryTitle(){return query.isEmpty()?category.title:"Search";}
    /** Switches this (preserved) home screen to a category, as the studio navigation does. */
    void show(Category next){if(next!=category){category=next;last=next;scroll=0;selected=null;if(next==Category.HOLLOWS)refreshRecords();}if(!query.isEmpty()){query="";if(search!=null)search.setValue("");}}

    // Layout, recomputed from the current window size.
    private int px,py,pw,ph;
    private boolean compact(){return width<420||height<230;}
    private final DmStage stage=new DmStage();
    private int sideW(){return compact()?92:SIDE_W;}
    private boolean previewPane(){return query.isEmpty()&&category==Category.HUDS&&pw-sideW()>=330;}
    private int listX(){return px+sideW()+8;}
    private int listW(){return pw-sideW()-16-(previewPane()?paneW()+8:0);}
    private int paneW(){return Math.min(260,(int)((pw-sideW())*0.42));}
    private int listTop(){return py+30;}
    private int visibleRows(){return Math.max(1,(py+ph-8-listTop())/ROW_H);}

    private List<Row> records=List.of();
    private int recordTicks;
    private boolean ready;
    /** Rebuilt twice a second while the Hollows page is open; never per frame. */
    private void refreshRecords(){
        var list=new ArrayList<Row>();
        for(var r:HollowsStructures.records())list.add(new Row(Category.HOLLOWS,"   "+r.label(),"   "+r.where()+"  ·  "+r.how(),null,null,null,null,null,null,null,0xFF000000|r.color()));
        if(list.isEmpty())list.add(new Row(Category.HOLLOWS,"   Nothing recorded yet","   Landmarks appear here once you've seen them in the Crystal Hollows.",null,null,null,null,null,null,null,FAINT));
        if(!list.equals(records)){records=List.copyOf(list);if(ready&&category==Category.HOLLOWS&&query.isEmpty())layoutRows();}
    }
    @Override public void tick(){super.tick();if(category==Category.HOLLOWS&&++recordTicks%10==0)refreshRecords();}
    private List<Row> shown(){
        if(query.isEmpty()&&category==Category.HOLLOWS){
            var list=new ArrayList<Row>();
            for(var r:all){if(r.category!=Category.HOLLOWS)continue;list.add(r);if(r.label.equals(RECORDS))list.addAll(records);}
            return list;
        }
        if(query.isEmpty())return all.stream().filter(r->r.category==category).toList();
        String q=query.toLowerCase(Locale.ROOT);
        return all.stream().filter(r->(r.label+" "+r.help+" "+r.category.title).toLowerCase(Locale.ROOT).contains(q))
            .collect(LinkedHashMap<String,Row>::new,(m,r)->m.putIfAbsent(r.label+"|"+(r.preview!=null),r),Map::putAll).values().stream().toList();
    }
    @Override protected void init(){
        pw=width;ph=height;px=0;py=0;
        if(search==null){
            search=new EditBox(font,0,0,10,10,Component.literal("Search settings"));
            search.setBordered(false);search.setTextColor(WHITE);
            search.setHint(Component.literal("Search").withColor(FAINT));search.setMaxLength(40);
            search.setResponder(text->{query=text.strip();scroll=0;layoutRows();});
        }
        search.setX(px+10);search.setY(py+29);search.setWidth(sideW()-20);addRenderableWidget(search);
        addRenderableWidget(new DmUi.Button(px+6,py+ph-24,sideW()-12,18,"Done",DmUi.Kind.SECONDARY,this::onClose));
        layoutRows();ready=true;
    }
    private void layoutRows(){
        for(var w:rowWidgets)removeWidget(w);
        rowWidgets.clear();
        var list=shown();scroll=Math.max(0,Math.min(scroll,list.size()-visibleRows()));
        if(selected==null||!list.contains(selected))selected=list.stream().filter(r->r.preview!=null).findFirst().orElse(null);
        int right=listX()+listW();
        for(int i=0;i<Math.min(visibleRows(),list.size()-scroll);i++){
            var row=list.get(scroll+i);int y=listTop()+i*ROW_H+5,x=right;
            boolean usable=row.usable();
            if(row.slider!=null){x-=100;rowWidgets.add(addRenderableWidget(sliderFor(x,y+3,100,row)));x-=42;}
            if(row.actionLabel!=null){
                int w=Math.max(50,font.width(row.actionLabel)+16);x-=w;
                String label=row.label.equals("Unlink Spotify")&&System.nanoTime()<unlinkUntil?"Confirm":row.actionLabel;
                var b=new DmUi.Button(x,y+1,w,18,label,label.equals("Confirm")?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->run(row));
                b.active=usable;b.setTooltip(Tooltip.create(Component.literal(row.help)));rowWidgets.add(addRenderableWidget(b));x-=6;
            }
            if(row.toggle!=null){
                x-=28;
                var t=new DmUi.Toggle(x,y+3,row.state==null?()->false:row.state,()->{row.toggle.run();selected=row;layoutRows();},row.label);
                t.active=usable;rowWidgets.add(addRenderableWidget(t));
            }
        }
    }
    private void run(Row row){
        selected=row;
        if(row.label.equals("Unlink Spotify")){
            long now=System.nanoTime();
            if(now<unlinkUntil){unlinkUntil=0;SpotifyMod.menuUnlink();}else unlinkUntil=now+4_000_000_000L;
            layoutRows();return;
        }
        if(row.action!=null)row.action.run();
        if(row.label.equals(RECORDS))refreshRecords();
    }
    static String sliderText(Slider s,double v){return s.unit.equals("%")?Math.round(v*100)+"%":s.unit.equals("s")?String.format(Locale.ROOT,"%.1f s",v):Math.round(v)+" "+s.unit;}
    private DmUi.Slider sliderFor(int x,int y,int w,Row row){var s=row.slider;return new DmUi.Slider(x,y,w,s.min,s.max,s.step,s.get,s.set,v->sliderText(s,v),row.label);}

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(px,py,px+pw,py+ph,PANEL);g.fill(px,py,px+sideW(),py+ph,SIDE);g.fill(px+sideW()-1,py,px+sideW(),py+ph,LINE);
        g.fill(px+sideW(),DmStudio.HEADER_H-1,px+pw,DmStudio.HEADER_H,LINE);
        DmUi.bold(g,"DM",px+10,py+9,WHITE);
        g.text(font,"Settings",px+12+DmUi.boldWidth("DM"),py+9,MUTED,false);
        DmUi.fieldBackground(g,search,true);
        // Sidebar categories (custom rows so selection, hover and spacing stay consistent).
        int cy=py+CAT_TOP;
        for(var c:Category.values()){
            boolean active=query.isEmpty()&&c==category,hover=mx>=px&&mx<px+sideW()&&my>=cy&&my<cy+CAT_H-2;
            if(active){DmUi.round(g,px+4,cy,sideW()-8,16,SELECT);g.fill(px+4,cy+2,px+6,cy+14,ACCENT);}
            else if(hover)DmUi.round(g,px+4,cy,sideW()-8,16,HOVER);
            g.text(font,c.title,px+12,cy+4,active?WHITE:MUTED,false);cy+=CAT_H;
        }
        // Heading.
        var list=shown();int lx=listX(),lw=listW();
        String heading=query.isEmpty()?category.title:"Results for \""+query+"\"";
        var bold=Component.literal(heading).withStyle(s->s.withBold(true));int headingW=font.width(bold);
        g.text(font,bold,lx,py+9,WHITE,false);
        String sub=query.isEmpty()?category.summary:list.size()+(list.size()==1?" setting":" settings");
        g.text(font,fit(sub,lw-headingW-8),lx+headingW+8,py+9,FAINT,false);

        // Rows.
        int count=Math.min(visibleRows(),list.size()-scroll);
        for(int i=0;i<count;i++){
            var row=list.get(scroll+i);int y=listTop()+i*ROW_H;
            boolean hover=mx>=lx&&mx<lx+lw&&my>=y&&my<y+ROW_H;
            if(row==selected&&previewPane())DmUi.round(g,lx-4,y,lw+4,ROW_H-2,SELECT);else if(hover)DmUi.round(g,lx-4,y,lw+4,ROW_H-2,HOVER);
            if(row.slider!=null){String v=sliderText(row.slider,row.slider.get.getAsDouble());g.text(font,v,lx+lw-100-6-font.width(v),y+10,MUTED,false);}
            int controls=controlsWidth(row),textW=Math.max(40,lw-controls-8);
            String label=query.isEmpty()?row.label:row.label+"  ·  "+row.category.title;
            g.text(font,fit(label,textW),lx+2,y+5,row.color!=0?row.color:row.usable()?WHITE:FAINT,false);
            g.text(font,fit(row.usable()?row.help:"Not installed.",textW),lx+2,y+17,FAINT,false);
            if(i<count-1)g.fill(lx,y+ROW_H-1,lx+lw,y+ROW_H,0x10FFFFFF);
        }
        if(list.isEmpty())g.text(font,"No settings match. Try another word.",lx+2,listTop()+6,MUTED,false);
        if(list.size()>visibleRows()){
            int track=visibleRows()*ROW_H,bar=Math.max(12,track*visibleRows()/list.size()),top=listTop()+(track-bar)*scroll/Math.max(1,list.size()-visibleRows());
            g.fill(lx+lw+2,top,lx+lw+4,top+bar,0x55FFFFFF);
        }
        if(previewPane())previewPane(g);
        super.extractRenderState(g,mx,my,delta);
    }
    private int controlsWidth(Row row){
        int w=0;
        if(row.slider!=null)w+=142;
        if(row.actionLabel!=null)w+=Math.max(50,font.width(row.actionLabel)+16)+4;
        if(row.toggle!=null)w+=28;
        return w;
    }
    /** Miniature of the whole screen with the element drawn by its own renderer at its saved place. */
    private void previewPane(GuiGraphicsExtractor g){
        int w=paneW(),x=px+pw-w-8,y=listTop();
        int h=Math.max(20,(int)Math.round(w*(double)height/Math.max(1,width)));
        g.text(font,"Preview",x,py+9,MUTED,false);
        // The studio's scenery stage: the HUD drawn by its own renderer at its saved place.
        stage.layout(x,y,w,h,width,height);
        stage.full(g,selected!=null&&selected.preview!=null?selected.preview:null);
        if(selected!=null&&selected.preview!=null){
            int ty=y+h+6;
            g.text(font,fit(selected.label,w),x,ty,WHITE,false);
            boolean on=selected.state==null||selected.state.getAsBoolean();
            g.text(font,on?"Shown in game":"Turned off",x,ty+11,on?GREEN:MUTED,false);
            g.textWithWordWrap(font,Component.literal("Edit opens the editor: drag, resize and style it there."),x,ty+25,w,FAINT,false);
        }else g.text(font,"Select a HUD",x+6,y+6,FAINT,false);
    }
    private String fit(String text,int width){
        if(width<=0)return "";
        if(font.width(text)<=width)return text;
        int end=text.length();
        while(end>0&&font.width(text.substring(0,end)+"…")>width)end--;
        return text.substring(0,end)+"…";
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(super.mouseClicked(e,twice))return true;
        if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;
        double mx=e.x(),my=e.y();
        int cy=py+CAT_TOP;
        for(var c:Category.values()){
            if(mx>=px&&mx<px+sideW()&&my>=cy&&my<cy+CAT_H){
                category=c;last=c;scroll=0;selected=null;if(c==Category.HOLLOWS)refreshRecords();
                if(!query.isEmpty()){query="";search.setValue("");}
                rebuildWidgets();return true;
            }
            cy+=CAT_H;
        }
        var list=shown();int lx=listX(),lw=listW();
        if(mx>=lx&&mx<lx+lw&&my>=listTop()){
            int index=scroll+(int)((my-listTop())/ROW_H);
            if(index<list.size()&&(my-listTop())/ROW_H<visibleRows()){selected=list.get(index);if(previewPane())layoutRows();return true;}
        }
        return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
        if(mx>=listX()&&mx<listX()+listW()+6&&vertical!=0){
            int max=Math.max(0,shown().size()-visibleRows()),next=Math.max(0,Math.min(max,scroll-(int)Math.signum(vertical)));
            if(next!=scroll){scroll=next;layoutRows();}
            return true;
        }
        return super.mouseScrolled(mx,my,horizontal,vertical);
    }
    @Override public void onClose(){Minecraft.getInstance().gui.setScreen(null);}
    @Override public boolean isPauseScreen(){return false;}
}
