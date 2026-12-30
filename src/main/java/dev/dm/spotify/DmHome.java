package dev.dm.spotify;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

/** Compact centred DM settings window: category sidebar, persistent search and one-line feature rows.
 *  Row text is fitted once per layout; scrolling only moves existing rows and draws them clipped. */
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
        f.add(feature(s,"boss-title","Boss spawn title","BOSS SPAWNED and COCOON titles, size and position.",DmIcons.TARGET,SlayerSpawnTitle::enabled,SlayerSpawnTitle::toggle,SlayerSpawnTitle::openEditor));
        f.add(feature(s,"spawn-marker","Spawn ring and beacon","Marks each boss's spawn, even with particles off.",DmIcons.TARGET,SlayerSpawnMarker::enabled,SlayerSpawnMarker::toggle,SlayerSpawnMarker::open));
        f.add(feature(s,"drop-sounds","Rare drop sounds","Import your own audio for SkyHanni rare-drop alerts.",DmIcons.SOUND,RareDropSounds::enabled,RareDropSounds::toggle,RareDropSounds::open));
        f.add(feature(s,"katana","Katana ability","Held katana, your own Voidgloom and ability status.",DmIcons.BLADE,KatanaAbility::enabled,KatanaAbility::toggle,KatanaAbility::open));
        f.add(feature(s,"highlights","Slayer highlights","Boss outlines, fill, tracers and the boss HUD.",DmIcons.CUBE,SlayerVisuals::enabled,SlayerVisuals::toggle,SlayerVisuals::open));
        f.add(feature(s,"lasers","Voidgloom lasers","Adjust colour and thickness of your own T4 boss's lasers.",DmIcons.EYE,EmanLasers::enabled,EmanLasers::toggle,EmanLasers::open));
        f.add(feature(s,"laser-timer","Voidgloom laser timer","Small server-timed countdown for your own T4 laser phase.",DmIcons.CLOCK,VoidgloomLaserTimer::enabled,VoidgloomLaserTimer::toggle,VoidgloomLaserTimer::open));
        f.add(feature(s,"slayer-progress","Slayer progress HUD","XP, RNG, kills/hour, ETA and the routine-chat filter.",DmIcons.GRID,SlayerHud::hudEnabled,SlayerHud::toggleHud,SlayerHud::openEditor));
        f.add(feature(s,"sven","T5 Sven solver","Possessed Alpha Chief outline and tracer.",DmIcons.TARGET,SvenSolver::enabled,SvenSolver::toggle,SvenSolver::open));
        f.add(feature(s,"rng-goal","RNG goal","Any RNG meter: turn off its selected item at your chosen percentage range.",DmIcons.SPARK,RngMilestoneAlerts::enabled,RngMilestoneAlerts::toggle,SlayerGoalTools::open));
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
        f.add(feature(p,"spotify-hud","Song display","Fonts, gradients, synced lyrics, background, position and size.",DmIcons.MUSIC,SpotifyHud::enabled,SpotifyHud::toggle,SpotifyHud::openEditor));
        f.add(feature(p,"party-sharing","Party song sharing","Anyone in party chat can request your song with !cl.",DmIcons.CHAT,SpotifyMod::partySharing,SpotifyMod::togglePartySharing,DmFeatureMenus::partySharing));
        f.add(page(p,"spotify-account","Spotify connection","Connect your account, check status and playback.",DmIcons.LINK,DmFeatureMenus::spotify));
        var c=Category.CHAT;
        f.add(feature(c,"chat-groups","Chat groups","Channel tabs and unread counts.",DmIcons.CHAT,ChatTools::tabs,ChatTools::toggleTabs,ChatTools::openTabs));
        f.add(feature(c,"chat-compact","Chat compacting","Combine repeated messages into a single counted line.",DmIcons.GRID,ChatTools::compact,ChatTools::toggleCompact,ChatTools::openCompact));
        f.add(feature(c,"chat-highlights","Chat highlights","Names, keywords, colours and mention sounds.",DmIcons.EYE,ChatTools::highlights,ChatTools::toggleHighlights,ChatTools::openHighlights));
        f.add(feature(c,"word-replacements","Word replacements","Rename displayed words, named colours and animated rainbow.",DmIcons.FONT,Words::enabled,Words::toggle,Words::open));
        f.add(feature(c,"chat-gifs","Chat GIFs","Saved GIFs, import/export and hover previews.",DmIcons.GRID,ChatGifs::enabled,ChatGifs::toggle,ChatGifs::open));
        f.add(page(c,"emoji","Chat emoji","Browse and copy emoji shortcodes.",DmIcons.CHAT,ChatEmoji::open));
        var t=Category.TOOLS;
        f.add(feature(t,"mob-nametags","Mob nametags","Hide ordinary names outside Dungeons; keep Slayer labels.",DmIcons.EYE,MobNames::enabled,MobNames::toggle,MobNames::open));
        f.add(feature(t,"hurt-flash","Mob damage flash","Adjust mob hit-flash colour and strength.",DmIcons.EYE,HurtFlash::enabled,HurtFlash::toggle,HurtFlash::open));
        f.add(feature(t,"loadout-title","Loadout change title","Your confirmed equipped loadout, clearly displayed over menus.",DmIcons.TARGET,LoadoutTitle::enabled,LoadoutTitle::toggle,LoadoutTitle::open));
        f.add(feature(t,"inventory","Inventory HUD","Rounded slots, grid, hotbar and your background image.",DmIcons.GRID,InventoryHud::enabled,InventoryHud::toggle,InventoryHud::open));
        f.add(feature(t,"ragnarok","Ragnarok cooldown","Ability cooldown, readiness and HUD position.",DmIcons.BLADE,RagnarokHud::enabled,RagnarokHud::toggle,RagnarokHud::openEditor));
        f.add(feature(t,"fire-veil","Fire Veil display","Circle or wall effect, plus a plain-text timer.",DmIcons.SPARK,FireVeil::enabled,FireVeil::toggle,FireVeil::open));
        f.add(feature(t,"player-scale","Scale Me","Your own model size and matching name height.",DmIcons.CUBE,ScaleMe::enabled,ScaleMe::toggle,ScaleMe::open));
        f.add(feature(t,"keybinds","Command keybinds","Keyboard and mouse shortcuts scoped by island.",DmIcons.TOOLS,CommandBindings::enabled,CommandBindings::toggle,CommandBindings::open));
        f.add(page(t,"reminders","Personal reminders","Real-time reminders, up to six at once.",DmIcons.CLOCK,GeneralTools::open));
        f.add(page(t,"coordinates","Copy coordinates","Copy your current block coordinates locally.",DmIcons.COMPASS,DmFeatureMenus::coordinates));
        f.add(feature(t,"m7-arrows","M7 arrow summaries","Automatic aim selection and a target for the next summary.",DmIcons.TARGET,DragonTracker::enabled,DragonTracker::toggle,DragonTracker::openTargets));
        f.add(feature(t,"title-font","Title lettering","BDcraft lettering with refined bold and spacing.",DmIcons.FONT,TitleFonts::enabled,TitleFonts::toggle,DmFeatureMenus::titleFont));
        f.add(feature(t,"craft-flips","Bazaar flipper","Cached craft and forge opportunities, costs and competition.",DmIcons.SPARK,()->EconomyTools.settings().flipsHud,()->{var st=EconomyTools.settings();st.flipsHud=!st.flipsHud;EconomyTools.save();},()->CraftFlipsPage.open(Category.TOOLS)));
        f.add(feature(t,"item-value","Item price breakdown","Estimated item value, upgrades, craft costs and the tooltip panel.",DmIcons.EYE,EconomyTools::itemValueEnabled,EconomyTools::toggleItemValue,()->HudStudio.open(ItemValueScreens.panelModel(),Category.TOOLS)));
        f.add(feature(t,"tooltip-scroll","Scrollable tooltips","Wheel scrolling, pinned item names and zoom.",DmIcons.TOOLS,TooltipScroll::enabled,TooltipScroll::toggle,TooltipScroll::open));
        f.add(feature(c,"chat-copy","Right-click copy","Copy a chat message without its repeat counter.",DmIcons.CHAT,ChatTools::copyEnabled,ChatTools::toggleCopy,ChatTools::openCopy));
        return List.copyOf(f);
    }
    static List<Feature> filter(List<Feature> source,Category category,String query){
        String q=query.strip().toLowerCase(Locale.ROOT);
        return source.stream().filter(f->q.isEmpty()?f.category==category:(f.title+" "+f.description+" "+f.category.title).toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    private static Category last=Category.SLAYER;
    private final List<Feature> all=catalog();
    private final List<AbstractWidget> rowWidgets=new ArrayList<>();
    private List<Feature> shown=List.of();
    private Category category;
    private String query="";
    private final DmScrollMotion scroll=new DmScrollMotion();
    private boolean barDragging,mouseFocus;
    private double barGrab;
    private EditBox search;
    private DmLibraryLayout.Rect window;
    private DmLibraryLayout.Home layout;
    private DmLibraryLayout.Rows rows;
    /** Keyboard/mouse selection; restored when Back returns to this same screen instance. */
    private int selected=-1;
    private String heading="",summary="",hint="",count="";
    private DmHome(Category c){super(Component.literal("DM Settings"));category=c;}
    static void registerCommands(com.mojang.brigadier.CommandDispatcher<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> d){
        d.register(literal("dm").executes(c->{open();return 1;}));
        d.register(literal("dmwords").executes(c->{Words.open();return 1;}));
        d.register(literal("currentsong").executes(c->{SpotifyMod.menuCurrentSong();return 1;}));
    }
    static void initialize(){ClientCommandRegistrationCallback.EVENT.register((d,r)->registerCommands(d));}
    static void open(){open(last);}
    static void open(String name){for(var c:Category.values())if(c.name().equalsIgnoreCase(name)){open(c);return;}open();}
    static void open(Category c){last=c==null?last:c;Minecraft.getInstance().schedule(()->Minecraft.getInstance().gui.setScreen(new DmHome(last)));}
    static void openNow(Category c){if(c!=null)last=c;Minecraft.getInstance().gui.setScreen(new DmHome(last));}
    Category category(){return query.isEmpty()?category:null;}
    String categoryTitle(){return query.isEmpty()?category.title:"Search";}
    void show(Category next){category=last=next;scroll.jump(0);selected=-1;query="";if(search!=null)search.setValue("");}

    @Override protected void init(){
        window=DmLibraryLayout.window(width,height);layout=DmLibraryLayout.home(window);
        var sr=layout.search();
        if(search==null){
            search=new EditBox(font,0,0,10,10,Component.literal("Search DM features"));
            search.setBordered(false);search.setTextColor(DmUi.TEXT);search.setMaxLength(64);
            search.setHint(Component.literal("Search features…").withColor(DmUi.FAINT));search.setValue(query);
            search.setResponder(s->{String q=s.strip();if(q.equals(query))return;query=q;scroll.jump(0);selected=-1;layoutRows();});
        }
        search.setX(sr.x()+6);search.setY(sr.y()+5);search.setWidth(Math.max(10,sr.w()-12));addRenderableWidget(search);
        var close=layout.close();addRenderableWidget(DmUi.Button.icon(close.x(),close.y(),close.w(),close.h(),"×","Close DM",DmUi.Kind.GHOST,this::onClose));
        var cats=Category.values();var items=DmLibraryLayout.sidebar(layout.sidebar(),cats.length);
        for(int i=0;i<cats.length;i++){
            var c=cats[i];int n=(int)all.stream().filter(f->f.category==c).count();
            addRenderableWidget(new CategoryTab(items.get(i),c,layout.rail(),n,()->query.isEmpty()&&category==c,()->{show(c);rebuildWidgets();}));
        }
        layoutRows();
        var row=selected>=0?rowWidget(selected):null;
        if(row!=null)setFocused(row);else setInitialFocus(search);
    }
    private void layoutRows(){
        if(layout==null)return;
        var focused=getFocused();if(focused instanceof FeatureRow||focused instanceof FeatureToggle)super.setFocused(null);
        for(var w:rowWidgets)removeWidget(w);rowWidgets.clear();
        shown=filter(all,category,query);
        heading=query.isEmpty()?category.title:"Search results";
        var t=layout.title();
        summary=DmUi.fit(query.isEmpty()?category.summary:shown.size()==1?"1 matching feature":shown.size()+" matching features",t.w());
        count=shown.size()==1?"1 feature":shown.size()+" features";
        hint=DmUi.fit(window.w()<380?"↑↓ select · Enter open · Space toggle":"↑↓ select · Enter open · Space toggle · Type to search · Esc close",Math.max(1,window.w()-28-DmUi.font().width(count)));
        rows=DmLibraryLayout.rows(layout.list(),shown.size(),0);scroll.limit(rows.maxScroll());
        rows=DmLibraryLayout.rows(layout.list(),shown.size(),(int)Math.floor(scroll.position()));
        for(int i=0;i<shown.size();i++){
            var f=shown.get(i);var r=rows.row(i);var toggle=f.toggle==null?null:DmLibraryLayout.toggle(r);
            rowWidgets.add(addWidget(new FeatureRow(i,r,toggle,f)));
            if(toggle!=null)rowWidgets.add(addWidget(new FeatureToggle(i,toggle,f)));
        }
        if(selected>=shown.size())selected=-1;
    }
    /** Moves existing rows when the whole-pixel scroll changes; no rows or text are rebuilt. */
    private void positionRows(){
        if(rows==null)return;
        int pixel=(int)Math.floor(scroll.position());if(pixel==rows.scroll())return;
        rows=DmLibraryLayout.rows(layout.list(),shown.size(),pixel);
        for(var widget:rowWidgets){
            if(widget instanceof FeatureRow row){var r=rows.row(row.index);row.rect=r;row.toggle=row.f.toggle==null?null:DmLibraryLayout.toggle(r);row.setX(r.x());row.setY(r.y());}
            else if(widget instanceof FeatureToggle toggle){var r=DmLibraryLayout.toggle(rows.row(toggle.index));toggle.setX(r.x());toggle.setY(r.y());}
        }
    }
    private FeatureRow rowWidget(int index){for(var w:rowWidgets)if(w instanceof FeatureRow r&&r.index==index)return r;return null;}
    private void openRow(FeatureRow row){selected=row.index;if(row.f.open!=null)row.f.open.run();}

    private final class FeatureRow extends DmUi.Control {
        final int index;final Feature f;DmLibraryLayout.Rect rect,toggle;final String title,description;final boolean two;
        FeatureRow(int index,DmLibraryLayout.Rect r,DmLibraryLayout.Rect toggle,Feature f){
            super(r.x(),r.y(),r.w(),r.h(),Component.literal("Open "+f.title+" settings"));
            this.index=index;rect=r;this.toggle=toggle;this.f=f;active=f.usable();two=r.h()>=26;
            int textW=Math.max(10,r.w()-31-(toggle==null?14:40));
            String desc=!active?"Needs its companion mod installed.":query.isEmpty()?f.description:f.category.title+" · "+f.description;
            title=DmUi.fit(f.title,textW);description=DmUi.fit(desc,textW);
            if(!two||!description.equals(desc)||!title.equals(f.title))setTooltip(Tooltip.create(Component.literal(f.title+"\n"+desc)));
        }
        @Override public boolean isMouseOver(double x,double y){return DmLibraryLayout.hit(layout.list(),rect,toggle,x,y)==DmLibraryLayout.Hit.ROW;}
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){return layout.list().contains(e.x(),e.y())&&super.mouseClicked(e,twice);}
        @Override void press(){openRow(this);}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();boolean on=f.state!=null&&f.state.getAsBoolean();
            boolean hover=isHovered()&&active,focus=isFocused();
            DmUi.round(g,x,y,w,h,hover?DmUi.RAISED_HI:focus?DmUi.RAISED:DmUi.PANEL);
            if(focus)DmUi.roundOutline(g,x,y,w,h,DmUi.ACCENT);
            if(on)g.fill(x+1,y+5,x+3,y+h-5,DmUi.OK);
            int tile=two?18:14,ty=y+(h-tile)/2;
            DmUi.round(g,x+7,ty,tile,tile,DmUi.PINK_WASH);f.icon.draw(g,x+7+(tile-12)/2,ty+(tile-12)/2,12);
            int tx=x+14+tile;
            if(two){DmUi.text(g,title,tx,y+5,active?DmUi.TEXT:DmUi.FAINT);DmUi.text(g,description,tx,y+16,DmUi.MUTED);}
            else DmUi.text(g,title,tx,y+(h-8)/2,active?DmUi.TEXT:DmUi.FAINT);
            if(toggle==null&&active)DmUi.text(g,"›",x+w-11,y+(h-8)/2,hover||focus?DmUi.ACCENT:DmUi.FAINT);
        }
    }
    private final class FeatureToggle extends DmUi.Toggle {
        final int index;
        FeatureToggle(int index,DmLibraryLayout.Rect r,Feature f){super(r.x(),r.y(),f.state,()->f.toggle.run(),f.title);this.index=index;active=f.usable();}
        @Override public boolean isMouseOver(double x,double y){return layout.list().contains(x,y)&&super.isMouseOver(x,y);}
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){return layout.list().contains(e.x(),e.y())&&super.mouseClicked(e,twice);}
    }
    @Override public void setFocused(GuiEventListener child){
        super.setFocused(child);
        int index=child instanceof FeatureRow row?row.index:child instanceof FeatureToggle toggle?toggle.index:-1;
        if(index<0||rows==null)return;
        selected=index;if(mouseFocus)return;
        double next=DmScrollMotion.reveal(scroll.position(),index*(rows.rowH()+rows.gap()),rows.rowH(),layout.list().h());
        if(next!=scroll.position()){scroll.jump(next);positionRows();}
    }
    /** Vertical category button; on narrow windows it becomes an icon with a tooltip. */
    private static final class CategoryTab extends DmUi.Control {
        final Category c;final BooleanSupplier selected;final Runnable action;final boolean rail;final String label,count;
        CategoryTab(DmLibraryLayout.Rect r,Category c,boolean rail,int count,BooleanSupplier selected,Runnable action){
            super(r.x(),r.y(),r.w(),r.h(),Component.literal(c.title));this.c=c;this.selected=selected;this.action=action;this.rail=rail;
            this.count=String.valueOf(count);label=DmUi.fit(c.title,Math.max(1,r.w()-24-DmUi.font().width(this.count)));
            if(rail)setTooltip(Tooltip.create(Component.literal(c.title+"\n"+c.summary)));
        }
        @Override void press(){action.run();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();boolean on=selected.getAsBoolean();
            if(on||hot())DmUi.round(g,x,y,w,h,on?DmUi.PINK_WASH:DmUi.RAISED);
            if(on)g.fill(x,y+3,x+2,y+h-3,DmUi.ACCENT);
            if(isFocused())DmUi.roundOutline(g,x,y,w,h,DmUi.ACCENT_LINE);
            int icon=Math.max(6,Math.min(10,h-4));
            if(rail){c.icon.draw(g,x+(w-icon)/2,y+(h-icon)/2,icon);return;}
            c.icon.draw(g,x+6,y+(h-icon)/2,icon);
            DmUi.text(g,label,x+20,y+(h-8)/2,on?DmUi.TEXT:DmUi.MUTED);
            DmUi.text(g,count,x+w-5-DmUi.font().width(count),y+(h-8)/2,DmUi.FAINT);
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){g.fill(0,0,width,height,DmUi.SCRIM);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        scroll.advance(System.nanoTime());positionRows();
        DmUi.window(g,window.x(),window.y(),window.w(),window.h());
        var hd=layout.header();
        DmUi.round(g,hd.x()+7,hd.y()+5,18,16,DmUi.PINK_WASH);DmUi.bold(g,"DM",hd.x()+9,hd.y()+9,DmUi.ACCENT);
        if(layout.search().x()-hd.x()>84)DmUi.text(g,"Settings",hd.x()+31,hd.y()+9,DmUi.MUTED);
        var sr=layout.search();DmUi.round(g,sr.x(),sr.y(),sr.w(),sr.h(),DmUi.FIELD);DmUi.roundOutline(g,sr.x(),sr.y(),sr.w(),sr.h(),search.isFocused()?DmUi.ACCENT_LINE:DmUi.LINE);
        g.fill(window.x()+1,hd.bottom(),window.right()-1,hd.bottom()+1,DmUi.LINE);
        var sb=layout.sidebar();g.fill(sb.x()+1,sb.y(),sb.right(),sb.bottom()-(layout.footer().h()==0?4:0),DmUi.SIDE);
        var t=layout.title();DmUi.bold(g,DmUi.fit(heading,t.w()),t.x(),t.y(),DmUi.TEXT);
        if(t.h()>=20)DmUi.text(g,summary,t.x(),t.y()+12,DmUi.MUTED);
        var a=layout.list();
        if(shown.isEmpty())DmUi.text(g,DmUi.fit(query.isEmpty()?"Nothing in this section.":"No features match \""+query+"\".",a.w()),a.x(),a.y()+6,DmUi.MUTED);
        boolean inList=a.contains(mx,my)&&!barDragging;int px=inList?mx:-1,py=inList?my:-1;
        g.enableScissor(a.x(),a.y(),a.right(),a.bottom());
        var pose=g.pose();pose.pushMatrix();pose.translate(0f,(float)-(scroll.position()-rows.scroll()));
        for(var w:rowWidgets)if(w.getY()<a.bottom()&&w.getY()+w.getHeight()>a.y())w.extractRenderState(g,px,py,delta);
        pose.popMatrix();g.disableScissor();
        if(rows.maxScroll()>0){
            int bx=a.right()-4,th=thumbHeight(),ty=thumbTop();boolean hot=barDragging||(mx>=bx-3&&mx<a.right()&&my>=a.y()&&my<a.bottom());
            g.fill(bx,a.y(),bx+3,a.bottom(),DmUi.LINE);g.fill(bx,ty,bx+3,ty+th,hot?DmUi.ACCENT:DmUi.CYAN);
        }
        var ft=layout.footer();
        if(ft.h()>0){DmUi.text(g,hint,ft.x(),ft.y(),DmUi.FAINT);DmUi.text(g,count,ft.right()-DmUi.font().width(count),ft.y(),DmUi.FAINT);}
        super.extractRenderState(g,mx,my,delta);
    }
    private int thumbHeight(){var a=layout.list();return Math.min(a.h(),Math.max(12,(int)((long)a.h()*a.h()/Math.max(1,rows.contentHeight()))));}
    private int thumbTop(){var a=layout.list();return a.y()+(int)Math.round((a.h()-thumbHeight())*scroll.position()/Math.max(1,rows.maxScroll()));}
    private void dragScrollbar(double y){var a=layout.list();scroll.jump((y-a.y()-barGrab)*rows.maxScroll()/Math.max(1,a.h()-thumbHeight()));positionRows();}
    /** Manual scrolling must not leave Enter/Space armed on a row that is now off screen. */
    private void clearRowFocus(){
        if(getFocused() instanceof FeatureRow||getFocused() instanceof FeatureToggle)super.setFocused(null);
        selected=-1;
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(layout!=null&&layout.list().contains(x,y)&&vertical!=0){clearRowFocus();scroll.wheel(vertical);return true;}
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        var a=layout.list();
        if(e.button()==InputConstants.MOUSE_BUTTON_LEFT&&rows.maxScroll()>0&&e.x()>=a.right()-7&&e.x()<a.right()&&e.y()>=a.y()&&e.y()<a.bottom()){
            int top=thumbTop();barGrab=e.y()>=top&&e.y()<top+thumbHeight()?e.y()-top:thumbHeight()/2d;
            clearRowFocus();barDragging=true;dragScrollbar(e.y());return true;
        }
        mouseFocus=true;
        try{return super.mouseClicked(e,twice);}finally{mouseFocus=false;}
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(barDragging&&e.button()==InputConstants.MOUSE_BUTTON_LEFT){dragScrollbar(e.y());return true;}return super.mouseDragged(e,dx,dy);}
    @Override public boolean mouseReleased(MouseButtonEvent e){if(barDragging){barDragging=false;return true;}return super.mouseReleased(e);}

    // ---- keyboard: arrows select rows, Enter opens, Space toggles, typing goes to search ---------
    @Override public boolean keyPressed(KeyEvent e){
        int k=e.key();var focus=getFocused();
        if(k==InputConstants.KEY_ESCAPE&&!query.isEmpty()){search.setValue("");setFocused(search);return true;}
        if(k==InputConstants.KEY_DOWN||k==InputConstants.KEY_UP){moveSelection(k==InputConstants.KEY_DOWN?1:-1);return true;}
        if(k==InputConstants.KEY_PAGEDOWN||k==InputConstants.KEY_PAGEUP){clearRowFocus();scroll.wheel((k==InputConstants.KEY_PAGEUP?1:-1)*Math.max(1,layout.list().h()-30)/32.0);return true;}
        if(focus!=search&&(k==InputConstants.KEY_HOME||k==InputConstants.KEY_END)&&!shown.isEmpty()){setFocused(rowWidget(k==InputConstants.KEY_HOME?0:shown.size()-1));return true;}
        if(focus==search&&(k==InputConstants.KEY_RETURN||k==InputConstants.KEY_NUMPADENTER)&&!shown.isEmpty()){var first=rowWidget(0);if(first!=null&&first.active)openRow(first);return true;}
        if(k==InputConstants.KEY_SPACE&&focus instanceof FeatureRow row&&row.f.toggle!=null&&row.active){row.playDownSound(Minecraft.getInstance().getSoundManager());row.f.toggle.run();return true;}
        return super.keyPressed(e);
    }
    @Override public boolean charTyped(CharacterEvent e){
        if(getFocused()!=search&&e.isAllowedChatCharacter()&&e.codepoint()!=' '){setFocused(search);return search.charTyped(e);}
        return super.charTyped(e);
    }
    private void moveSelection(int dir){
        var focus=getFocused();
        int current=focus instanceof FeatureRow row?row.index:focus instanceof FeatureToggle toggle?toggle.index:-1;
        if(shown.isEmpty()){setFocused(search);return;}
        int next=current<0?(dir>0?0:-1):current+dir;
        if(next<0){selected=-1;setFocused(search);return;}
        setFocused(rowWidget(Math.min(shown.size()-1,next)));
    }
    @Override public void onClose(){Minecraft.getInstance().gui.setScreen(null);}
    @Override public boolean isPauseScreen(){return false;}
}
