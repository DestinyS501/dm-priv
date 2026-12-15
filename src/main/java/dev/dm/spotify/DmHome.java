package dev.dm.spotify;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;
import java.util.function.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

/** Native feature library. Visible cards and wrapped text are built on layout/search changes only. */
public final class DmHome extends Screen {
    enum Category {
        SLAYER("Slayer","Boss encounters, alerts and visual cues.",DmIcons.SWORDS),
        MINING("Mining","Corpses, lanterns and mining reminders.",DmIcons.PICK),
        HOLLOWS("Hollows","Discovered structures and familiar landmarks.",DmIcons.COMPASS),
        FISHING("Fishing","Your rod, catches and rare-creature effects.",DmIcons.FISH),
        SPOTIFY("Spotify","Your music, styled your way.",DmIcons.MUSIC),
        CHAT("Chat","Channels, repeated messages and highlights.",DmIcons.CHAT),
        TOOLS("Tools","Shortcuts, overlays and everyday controls.",DmIcons.TOOLS);
        final String title,summary;final DmIcons icon;
        Category(String title,String summary,DmIcons icon){this.title=title;this.summary=summary;this.icon=icon;}
    }
    record Feature(Category category,String id,String title,String description,DmIcons icon,BooleanSupplier state,Runnable toggle,Runnable open,BooleanSupplier available){
        boolean usable(){return available==null||available.getAsBoolean();}
    }
    private static Feature feature(Category c,String id,String title,String description,DmIcons icon,BooleanSupplier state,Runnable toggle,Runnable open){return new Feature(c,id,title,description,icon,state,toggle,open,null);}
    private static Feature page(Category c,String id,String title,String description,DmIcons icon,Runnable open){return feature(c,id,title,description,icon,null,null,open);}

    /** Every feature has one home. Sub-settings and external links live inside their feature pages. */
    static List<Feature> catalog(){
        var f=new ArrayList<Feature>();var s=Category.SLAYER;
        f.add(feature(s,"eman","Eman double-skip","Laser-synced action cues for your own T4 boss.",DmIcons.SWORDS,EmanSkip::enabled,EmanSkip::toggle,EmanSkip::open));
        f.add(feature(s,"boss-title","Boss spawn title","BOSS SPAWNED and COCOON titles, size and position.",DmIcons.TARGET,SlayerSpawnTitle::enabled,SlayerSpawnTitle::toggle,SlayerSpawnTitle::openEditor));
        f.add(feature(s,"spawn-marker","Spawn ring and beacon","Marks each boss's spawn, even with particles off.",DmIcons.TARGET,SlayerSpawnMarker::enabled,SlayerSpawnMarker::toggle,SlayerSpawnMarker::open));
        f.add(feature(s,"drop-sounds","Rare drop sounds","Import your own audio for SkyHanni rare-drop alerts.",DmIcons.SOUND,RareDropSounds::enabled,RareDropSounds::toggle,RareDropSounds::open));
        f.add(feature(s,"katana","Katana ability","Held katana, your own Voidgloom and ability status.",DmIcons.BLADE,KatanaAbility::enabled,KatanaAbility::toggle,KatanaAbility::open));
        f.add(feature(s,"rng-alert","RNG 70% alert","The cat, boom and selected-item Slayer/Dungeon milestone.",DmIcons.SPARK,RngMilestoneAlerts::enabled,RngMilestoneAlerts::toggle,RngMilestoneAlerts::open));
        f.add(feature(s,"highlights","Slayer highlights","Boss outlines, fill, tracers and the boss HUD.",DmIcons.CUBE,SlayerVisuals::enabled,SlayerVisuals::toggle,SlayerVisuals::open));
        f.add(feature(s,"lasers","Voidgloom lasers","Bright, adjustable colour for your T4 boss's lasers.",DmIcons.EYE,EmanLasers::enabled,EmanLasers::toggle,EmanLasers::open));
        f.add(feature(s,"slayer-progress","Slayer progress HUD","XP, RNG, kills/hour, ETA and the routine-chat filter.",DmIcons.GRID,SlayerHud::hudEnabled,SlayerHud::toggleHud,SlayerHud::openEditor));
        f.add(feature(s,"sven","T5 Sven solver","Possessed Alpha Chief outline and tracer.",DmIcons.TARGET,SvenSolver::enabled,SvenSolver::toggle,SvenSolver::open));
        f.add(page(s,"rng-goal","RNG goal","Remaining XP, bosses left and meter ETA.",DmIcons.SPARK,SlayerGoalTools::open));
        f.add(new Feature(s,"ionic-slayer","Ionic Slayer helpers","Your installed Ionic helpers and their settings.",DmIcons.LINK,null,null,SlayerVisuals::openIonic,()->FabricLoader.getInstance().isModLoaded("ionic")));
        var m=Category.MINING;
        f.add(feature(m,"corpses","Corpse labels","Lapis, Tungsten, Umber and Vanguard highlights.",DmIcons.CUBE,CorpseEsp::enabled,CorpseEsp::toggle,CorpseEsp::open));
        f.add(feature(m,"trevor","Trevor rarity title","Focus lock animation with rarity and location.",DmIcons.TARGET,TrevorTitle::enabled,TrevorTitle::toggle,TrevorTitle::open));
        f.add(feature(m,"wisp","Lantern reminder","Expiry title and your chosen audio.",DmIcons.SPARK,WispLantern::enabled,WispLantern::toggle,WispLantern::open));
        f.add(feature(m,"rogue","Rogue Sword reminder","Ability-expiry reminder while mining in The End.",DmIcons.CLOCK,RogueReminder::enabled,RogueReminder::toggle,DmFeatureMenus::rogue));
        f.add(feature(m,"dark-end","Dark End","End-only terrain palette, compatible with your overlay.",DmIcons.CUBE,DarkEnd::enabled,DarkEnd::toggle,DmFeatureMenus::darkEnd));
        var h=Category.HOLLOWS;
        f.add(feature(h,"landmarks","Hollows landmarks","Detection, range, label style and through-wall settings.",DmIcons.COMPASS,HollowsStructures::enabled,()->HollowsStructures.enabled(!HollowsStructures.enabled()),DmFeatureMenus::hollows));
        f.add(page(h,"landmark-types","Landmark labels","Choose which structures are recorded and labelled.",DmIcons.EYE,DmFeatureMenus::landmarkTypes));
        f.add(page(h,"survey","Survey records","The landmarks discovered in this lobby.",DmIcons.GRID,DmFeatureMenus::survey));
        var fi=Category.FISHING;
        f.add(feature(fi,"fishing-helper","Fishing helper","Rod restoration, recast and ability controls.",DmIcons.FISH,FishingHelper::enabled,FishingHelper::toggle,FishingHelper::open));
        f.add(feature(fi,"rare-pulse","Rare sea-creature pulse","Vibrant screen-edge effects following RFU rare alerts.",DmIcons.SPARK,RareSeaPulse::enabled,RareSeaPulse::toggle,RareSeaPulse::open));
        var p=Category.SPOTIFY;
        f.add(feature(p,"spotify-hud","Song display","Fonts, gradients, background, position and size.",DmIcons.MUSIC,SpotifyHud::enabled,SpotifyHud::toggle,SpotifyHud::openEditor));
        f.add(feature(p,"party-sharing","Party song sharing","Anyone in party chat can request your song with !cl.",DmIcons.CHAT,SpotifyMod::partySharing,SpotifyMod::togglePartySharing,DmFeatureMenus::partySharing));
        f.add(page(p,"spotify-account","Spotify connection","Connect your account, check status and playback.",DmIcons.LINK,DmFeatureMenus::spotify));
        var c=Category.CHAT;
        f.add(feature(c,"chat-groups","Chat groups","Channel tabs and unread counts.",DmIcons.CHAT,ChatTools::tabs,ChatTools::toggleTabs,ChatTools::openTabs));
        f.add(feature(c,"chat-compact","Chat compacting","Combine repeated messages into a single counted line.",DmIcons.GRID,ChatTools::compact,ChatTools::toggleCompact,ChatTools::openCompact));
        f.add(feature(c,"chat-highlights","Chat highlights","Names, keywords, colours and mention sounds.",DmIcons.EYE,ChatTools::highlights,ChatTools::toggleHighlights,ChatTools::openHighlights));
        f.add(feature(c,"chat-gifs","Chat GIFs","Saved GIFs, import/export and hover previews.",DmIcons.GRID,ChatGifs::enabled,ChatGifs::toggle,ChatGifs::open));
        f.add(page(c,"emoji","Chat emoji","Browse and copy emoji shortcodes.",DmIcons.CHAT,ChatEmoji::open));
        var t=Category.TOOLS;
        f.add(feature(t,"inventory","Inventory HUD","Rounded slots, grid, hotbar and your background image.",DmIcons.GRID,InventoryHud::enabled,InventoryHud::toggle,InventoryHud::open));
        f.add(feature(t,"ragnarok","Ragnarok cooldown","Ability cooldown, readiness and HUD position.",DmIcons.BLADE,RagnarokHud::enabled,RagnarokHud::toggle,RagnarokHud::openEditor));
        f.add(feature(t,"fire-veil","Fire Veil display","Circle or wall effect, plus a plain-text timer.",DmIcons.SPARK,FireVeil::enabled,FireVeil::toggle,FireVeil::open));
        f.add(feature(t,"player-scale","Scale Me","Your own model size and matching name height.",DmIcons.CUBE,ScaleMe::enabled,ScaleMe::toggle,ScaleMe::open));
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
    private int scroll,contentTop,headerBottom;
    private EditBox search;
    private DmLibraryLayout.Grid grid;
    private DmHome(Category c){super(Component.literal("DM Feature Library"));category=c;}
    static void registerCommands(com.mojang.brigadier.CommandDispatcher<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> d){
        d.register(literal("dm").executes(c->{open();return 1;}));
        d.register(literal("currentsong").executes(c->{SpotifyMod.menuCurrentSong();return 1;}));
    }
    static void initialize(){ClientCommandRegistrationCallback.EVENT.register((d,r)->registerCommands(d));}
    static void open(){open(last);}
    static void open(String name){for(var c:Category.values())if(c.name().equalsIgnoreCase(name)){open(c);return;}open();}
    static void open(Category c){last=c==null?last:c;Minecraft.getInstance().schedule(()->Minecraft.getInstance().gui.setScreen(new DmHome(last)));}
    static void openNow(Category c){if(c!=null)last=c;Minecraft.getInstance().gui.setScreen(new DmHome(last));}
    Category category(){return query.isEmpty()?category:null;}
    String categoryTitle(){return query.isEmpty()?category.title:"Search";}
    void show(Category next){category=last=next;scroll=0;query="";if(search!=null)search.setValue("");}

    @Override protected void init(){
        boolean narrow=width<420&&height>=230;headerBottom=narrow?57:34;
        if(search==null){search=new EditBox(font,0,0,10,10,Component.literal("Find a DM feature"));search.setBordered(false);search.setTextColor(DmUi.TEXT);search.setHint(Component.literal("Find any feature...").withColor(DmUi.MUTED));search.setMaxLength(64);search.setValue(query);search.setResponder(s->{query=s.strip();scroll=0;layoutCards();});}
        int sw=narrow?width-30:Math.min(184,Math.max(110,width/3));
        search.setX(narrow?14:width-sw-36);search.setY(narrow?39:13);search.setWidth(sw);addRenderableWidget(search);
        addRenderableWidget(DmUi.Button.icon(width-25,8,18,18,"x","Close DM",DmUi.Kind.GHOST,this::onClose));
        var cats=Category.values();var tabs=DmLibraryLayout.tabs(width,headerBottom+3,Arrays.stream(cats).mapToInt(c->font.width(c.title)).toArray());
        for(int i=0;i<cats.length;i++){var c=cats[i];var r=tabs.items().get(i);addRenderableWidget(new CategoryTab(r,c,()->query.isEmpty()&&category==c,()->{show(c);rebuildWidgets();}));}
        headerBottom=tabs.bottom()+5;contentTop=headerBottom+35;
        layoutCards();
    }
    private void layoutCards(){
        for(var card:cards)removeWidget(card);cards.clear();
        shown=filter(all,category,query);grid=DmLibraryLayout.cards(width,height,contentTop,shown.size(),scroll);scroll=grid.scroll();
        for(int slot=0;slot<grid.visible();slot++){
            var f=shown.get(grid.first()+slot);var r=grid.cell(slot);var toggle=f.toggle==null?null:DmLibraryLayout.toggle(r);
            var card=new FeatureCard(r,toggle,f);cards.add(addRenderableWidget(card));
            if(toggle!=null){var b=new DmUi.Toggle(toggle.x(),toggle.y(),f.state,()->f.toggle.run(),f.title);b.active=f.usable();cards.add(addRenderableWidget(b));}
        }
    }
    private final class FeatureCard extends DmUi.Control {
        final Feature f;final DmLibraryLayout.Rect rect,toggle;final List<FormattedCharSequence> title,description;
        FeatureCard(DmLibraryLayout.Rect r,DmLibraryLayout.Rect toggle,Feature f){
            super(r.x(),r.y(),r.w(),r.h(),Component.literal("Open "+f.title+" settings"));rect=r;this.toggle=toggle;this.f=f;active=f.usable();
            title=font.split(Component.literal(f.title).withStyle(s->s.withBold(true)),Math.max(20,r.w()-22));
            description=font.split(Component.literal(active?f.description:"Required mod is not installed."),Math.max(20,r.w()-22));
            setTooltip(Tooltip.create(Component.literal(f.title+"\n"+f.description)));
        }
        @Override public boolean isMouseOver(double x,double y){return super.isMouseOver(x,y)&&DmLibraryLayout.hit(rect,toggle,x,y)==DmLibraryLayout.Hit.CARD;}
        @Override void press(){if(f.open!=null)f.open.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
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
        g.fill(0,0,width,height,DmUi.BG);g.fill(14,0,width/2,1,DmUi.ACCENT);g.fill(width/2,0,width-14,1,DmUi.CYAN);
        DmUi.round(g,10,7,23,23,DmUi.PINK_WASH);DmUi.bold(g,"DM",14,14,DmUi.ACCENT);
        DmUi.bold(g,"Feature Library",40,10,DmUi.TEXT);DmUi.text(g,"Your SkyBlock toolkit.",40,22,DmUi.MUTED);DmUi.fieldBackground(g,search,true);
        g.fill(0,headerBottom,width,headerBottom+1,DmUi.LINE);
        int left=grid==null?12:grid.area().x();DmUi.bold(g,query.isEmpty()?category.title:"Search results",left,headerBottom+9,DmUi.TEXT);
        String sub=query.isEmpty()?category.summary:shown.size()+" matching features";DmUi.text(g,DmUi.fit(sub,width-left*2),left,headerBottom+22,DmUi.MUTED);
        if(shown.isEmpty())DmUi.text(g,"No matching features. Try another word.",left,contentTop+14,DmUi.MUTED);
        if(grid!=null&&grid.maxScroll()>0){int track=grid.area().h(),bar=Math.max(10,track*grid.rows()/Math.max(1,grid.totalRows())),top=grid.area().y()+(track-bar)*scroll/grid.maxScroll();g.fill(width-4,top,width-2,top+bar,DmUi.ACCENT_LINE);}
        DmUi.text(g,"DM / Personal settings",left,height-11,DmUi.FAINT);
        if(width>=480)DmUi.text(g,"Click a card to open settings",width-left-font.width("Click a card to open settings"),height-11,DmUi.FAINT);
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(grid!=null&&grid.area().contains(x,y)&&vertical!=0){int next=Math.clamp(scroll-(int)Math.signum(vertical),0,grid.maxScroll());if(next!=scroll){scroll=next;layoutCards();}return true;}
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public void onClose(){Minecraft.getInstance().gui.setScreen(null);}
    @Override public boolean isPauseScreen(){return false;}
}
