package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import java.util.*;

/** /dm pages for the profit trackers, item value and big-drop alerts. */
final class ProfitPages {
    private ProfitPages(){}
    private static String confirm="";
    private static List<SkyHanniImport.Profile> found;

    static boolean enabled(ProfitTracker t){return t.hud.enabled;}
    static void toggle(ProfitTracker t){t.hud.enabled=!t.hud.enabled;ProfitTrackers.save();}
    static void open(ProfitTracker t,DmHome.Category section){
        confirm="";
        DmStudio.show(()->new FormPage(t.title,"Same data and prices as SkyHanni's tracker, drawn from cached text.",section,(p,w,i)->{
            w.header("Display");
            w.toggle("Show HUD","Open your inventory or chat to hover lines, switch session/all-time and copy.",()->t.hud.enabled,()->toggle(t));
            w.toggle("Session view","Off shows your all-time totals.",()->t.hud.session,()->{t.hud.session=!t.hud.session;t.changed();ProfitTrackers.save();});
            w.slider("Items shown",3,30,1,()->t.hud.shown,v->{t.hud.shown=(int)Math.round(v);t.changed();ProfitTrackers.save();},v->String.valueOf(Math.round(v)));
            w.link("Move & resize",null,null,()->p.open(()->new HudStudio(t.model(section),section)));
            if(t==ProfitTrackers.SLAYER){
                w.header("Slayer areas");
                var s=ProfitTrackers.settings();
                w.toggle("Voidgloom in Dragon's Nest",null,()->s.voidgloomInNest,()->{s.voidgloomInNest=!s.voidgloomInNest;ProfitTrackers.save();});
                w.toggle("Voidgloom outside named areas",null,()->s.voidgloomInNoArea,()->{s.voidgloomInNoArea=!s.voidgloomInNoArea;ProfitTrackers.save();});
                w.toggle("Revenant in the Graveyard",null,()->s.revenantInGraveyard,()->{s.revenantInGraveyard=!s.revenantInGraveyard;ProfitTrackers.save();});
                w.header("History and luck");
                w.toggle("Record slayer sessions","Per-sitting profit/hour, kills and drops. View with /dm slayer profit.",()->s.slayerSessions,()->{s.slayerSessions=!s.slayerSessions;ProfitTrackers.save();});
                w.toggle("Drop luck in tracker hovers","Luck vs the wiki odds when you hover a drop. Full menu: /dm slayer luck.",()->s.luckTooltip,()->{s.luckTooltip=!s.luckTooltip;ProfitTrackers.save();});
            }
            if(t==ProfitTrackers.CORPSE){
                var s=ProfitTrackers.settings();
                w.toggle("Only in the Mineshaft",null,()->s.corpseOnlyInMineshaft,()->{s.corpseOnlyInMineshaft=!s.corpseOnlyInMineshaft;ProfitTrackers.save();});
            }
            w.header("Items (all-time)");
            var d=t.view(false);
            var rows=new ArrayList<>(d.items.entrySet());
            rows.sort((a,b)->Double.compare(ProfitTracker.price(b.getKey())*b.getValue().totalAmount,ProfitTracker.price(a.getKey())*a.getValue().totalAmount));
            if(rows.isEmpty())w.note("Nothing recorded yet. Import your SkyHanni history from Profit tracker settings.");
            for(var r:rows.subList(0,Math.min(25,rows.size()))){
                var e=r.getValue();String id=r.getKey();
                w.link(SkyText.clean(SkyData.displayName(id)),SkyText.grouped(e.totalAmount)+"x · "+SkyText.coins(ProfitTracker.price(id)*e.totalAmount),()->e.hidden?"Hidden":"Shown",()->{t.toggleHidden(id);ProfitTrackers.save();p.refresh();});
            }
            w.header("Reset");
            w.buttons("Reset session",DmUi.Kind.SECONDARY,()->{t.resetSession();p.refresh();},
                confirm.equals(t.id)?"Click again to erase all-time":"Reset all-time",DmUi.Kind.SECONDARY,()->{
                    if(confirm.equals(t.id)){t.resetAll();ProfitTrackers.save();confirm="";DmChat.send(t.title+" all-time totals were reset.");}else confirm=t.id;
                    p.refresh();});
            var all=t.view(false);var ses=t.view(true);
            i.header("All-time");i.note("Profit: "+SkyText.coins(t.profit(all))+" · uptime "+SkyText.duration(all.uptimeMs));
            i.header("This session");i.note("Profit: "+SkyText.coins(t.profit(ses))+" · uptime "+SkyText.duration(ses.uptimeMs));
            i.link("Profit tracker settings",null,null,()->settings(section));
        }).feature(()->t.hud.enabled,()->toggle(t)));
    }

    static void settings(DmHome.Category section){
        DmStudio.show(()->new FormPage("Profit tracker settings","Prices, big-drop alerts and SkyHanni import.",section,(p,w,i)->{
            var s=ProfitTrackers.settings();
            var sources=List.of(SkyData.Source.values());
            w.header("Prices");
            w.choice("Tracker prices",sources,()->s.trackerSource,v->{s.trackerSource=v;for(var t:ProfitTrackers.ALL)t.changed();ProfitTrackers.save();},ProfitPages::name);
            w.toggle("Exclude hidden items from profit",null,()->s.excludeHidden,()->{s.excludeHidden=!s.excludeHidden;for(var t:ProfitTrackers.ALL)t.changed();ProfitTrackers.save();});
            w.toggle("Profit per hour",null,()->s.profitPerHour,()->{s.profitPerHour=!s.profitPerHour;for(var t:ProfitTrackers.ALL)t.changed();ProfitTrackers.save();});
            w.toggle("Uptime",null,()->s.showUptime,()->{s.showUptime=!s.showUptime;for(var t:ProfitTrackers.ALL)t.changed();ProfitTrackers.save();});
            w.toggle("Recent drops",null,()->s.recentDrops,()->{s.recentDrops=!s.recentDrops;ProfitTrackers.save();});
            w.slider("AFK timeout",10,600,5,()->s.afkSeconds,v->{s.afkSeconds=(int)Math.round(v);ProfitTrackers.save();},v->Math.round(v)+"s");
            w.button("Refresh prices now",DmUi.Kind.SECONDARY,SkyData::refreshNow);

            w.header("Big-drop alerts");
            w.slider("Minimum value",0,100_000_000,500_000,()->s.alertThreshold,v->{s.alertThreshold=v;ProfitTrackers.save();},v->SkyText.coins(v)+" coins");
            w.toggle("Chat message",null,()->s.alertChat,()->{s.alertChat=!s.alertChat;ProfitTrackers.save();});
            w.toggle("Title",null,()->s.alertTitle,()->{s.alertTitle=!s.alertTitle;ProfitTrackers.save();});
            w.toggle("Totem animation","Off by default while NoPo and SkyHanni both run, so it doesn't double up.",s::totem,()->{s.alertTotem=!s.totem();ProfitTrackers.save();});
            w.toggle("Custom rare-drop sound","Plays your Rare drop sounds audio.",()->s.alertSound,()->{s.alertSound=!s.alertSound;ProfitTrackers.save();});
            w.button("Preview alert",DmUi.Kind.PRIMARY,BigDropAlert::preview);

            w.link("Item value tooltip and panel","Its own page: tooltip options and moving the panel.",null,()->p.open(()->new HudStudio(ProfitScreens.panelModel(),section)));

            w.header("Import from SkyHanni");
            if(found==null)found=SkyHanniImport.scan();
            if(found.isEmpty())w.note("No SkyHanni tracker data found in config/skyhanni/config.json.");
            for(var f:found){
                w.note("Profile "+f.name()+": "+f.summary());
                w.button(confirm.equals("import:"+f.name())?"Click again to replace DM's totals":"Import profile "+f.name(),DmUi.Kind.SECONDARY,()->{
                    if(confirm.equals("import:"+f.name())){SkyHanniImport.apply(f);confirm="";DmChat.send("Imported SkyHanni tracker history from profile "+f.name()+".");}
                    else confirm="import:"+f.name();
                    p.refresh();});
            }
            w.note("Reads SkyHanni's file only; it is never changed. Importing replaces DM's all-time totals for these four trackers.");
            i.header("Price data");i.note(SkyData.status());
            i.note(SkyData.items().byId().size()+" items · "+SkyData.prices().bazaar().size()+" bazaar · "+SkyData.prices().bin().size()+" BIN prices");
            if(FabricLoader.getInstance().isModLoaded("skyhanni"))i.note("SkyHanni is still installed, so both mods may announce the same drop.");
        }));
    }
    private static String name(SkyData.Source s){return s==SkyData.Source.INSTANT_BUY?"Bazaar instant buy":"Bazaar instant sell";}
}
