package dev.dm.spotify;

import java.util.*;

/** Small feature pages that replace immediate actions and duplicated settings on the old home. */
final class DmFeatureMenus {
    private DmFeatureMenus(){}
    static void partySharing(){
        FormPage.open("Party song sharing","Your current song, requested by anyone in Hypixel party chat.",DmHome.Category.SPOTIFY,SpotifyMod::partySharing,SpotifyMod::togglePartySharing,(p,w,i)->{
            w.toggle("Share in party","Anyone in your party can type !cl.",SpotifyMod::partySharing,SpotifyMod::togglePartySharing);
            w.note("Each DM user with Spotify linked and sharing enabled replies with their own song. The shared outgoing queue and five-second request cooldown remain active.");
            w.button("Show my current song",DmUi.Kind.SECONDARY,SpotifyMod::menuCurrentSong);
            i.link("Spotify connection",null,null,()->p.open(DmFeatureMenus::spotifyPage));
        });
    }
    static void spotify(){DmStudio.show(DmFeatureMenus::spotifyPage);}
    private static FormPage spotifyPage(){
        long[] confirmUntil={0};
        return new FormPage("Spotify connection","Account and playback controls. Your saved connection is retained.",DmHome.Category.SPOTIFY,(p,w,i)->{
            w.header("Account");
            w.button("Check connection",DmUi.Kind.SECONDARY,SpotifyMod::menuStatus);
            w.button("Link Spotify",DmUi.Kind.PRIMARY,SpotifyMod::menuLink);
            w.button(System.nanoTime()<confirmUntil[0]?"Confirm unlink":"Unlink Spotify",DmUi.Kind.GHOST,()->{
                long now=System.nanoTime();if(now<confirmUntil[0]){confirmUntil[0]=0;SpotifyMod.menuUnlink();}else confirmUntil[0]=now+4_000_000_000L;p.refresh();
            });
            w.header("Playback");
            w.button("Show current song",DmUi.Kind.SECONDARY,SpotifyMod::menuCurrentSong);
            w.button("Skip to next song",DmUi.Kind.SECONDARY,SpotifyMod::menuNextSong);
            i.note("Unlink needs two clicks within four seconds. It removes only the saved Spotify connection.");
            i.link("Song display",null,null,SpotifyHud::openEditor);
            i.link("Party sharing",null,null,DmFeatureMenus::partySharing);
        });
    }
    static void rogue(){FormPage.open("Rogue Sword reminder","Ability expiry in The End.",DmHome.Category.MINING,RogueReminder::enabled,RogueReminder::toggle,(p,w,i)->{
        w.toggle("Enabled",null,RogueReminder::enabled,RogueReminder::toggle);
        w.note(RogueReminder.status());w.button("Refresh status",DmUi.Kind.SECONDARY,p::refresh);
    });}
    static void darkEnd(){FormPage.open("Dark End","End-only block palette.",DmHome.Category.SLAYER,DarkEnd::enabled,DarkEnd::toggle,(p,w,i)->{
        w.toggle("Enabled",null,DarkEnd::enabled,DarkEnd::toggle);
        w.note("Uses the separate DM Dark End resource overlay. Your resource-pack order is preserved.");
    });}
    static void coordinates(){FormPage.open("Copy coordinates","Copies coordinates locally; sends no chat.",DmHome.Category.GENERAL,(p,w,i)->{
        w.button("Copy current coordinates",DmUi.Kind.PRIMARY,GeneralTools::copyCoordinates);
    });}
    static void titleFont(){FormPage.open("Title lettering","Keep your selected BDcraft/resource-pack font.",DmHome.Category.GENERAL,TitleFonts::enabled,TitleFonts::toggle,(p,w,i)->{
        w.toggle("Refined lettering","Lighter synthetic bold and matching spacing on alerts.",TitleFonts::enabled,TitleFonts::toggle);
        w.note("Your selected resource-pack typeface stays active. This changes alert lettering, not your HUD positions or chat preferences.");
    });}
    static void hollows(){FormPage.open("Hollows landmarks","Detection, visibility and label settings for this lobby.",DmHome.Category.MINING,HollowsStructures::enabled,()->HollowsStructures.enabled(!HollowsStructures.enabled()),(p,w,i)->{
        w.header("Detection");
        w.toggle("Enabled",null,HollowsStructures::enabled,()->HollowsStructures.enabled(!HollowsStructures.enabled()));
        w.toggle("Loaded terrain scan","NPC and visited-area backup stay active.",HollowsStructures::blockScan,()->HollowsStructures.blockScan(!HollowsStructures.blockScan()));
        w.button("Rescan received terrain",DmUi.Kind.SECONDARY,HollowsStructures::rescan);
        w.header("Labels");
        w.toggle("Through walls",null,HollowsStructures::throughWalls,()->HollowsStructures.throughWalls(!HollowsStructures.throughWalls()));
        w.slider("Label size",.75,2.5,.05,HollowsStructures::scale,HollowsStructures::scale,v->Math.round(v*100)+"%");
        w.slider("Visible range",50,1200,10,HollowsStructures::range,HollowsStructures::range,v->Math.round(v)+" m");
        w.toggle("Anchor outline",null,HollowsStructures::outline,()->HollowsStructures.outline(!HollowsStructures.outline()));
        w.toggle("Dark label backing",null,HollowsStructures::background,()->HollowsStructures.background(!HollowsStructures.background()));
        i.link("Landmark labels",null,null,DmFeatureMenus::landmarkTypes);i.link("Survey records",null,null,DmFeatureMenus::survey);
    });}
    static void landmarkTypes(){FormPage.open("Landmark labels","Choose which landmarks are recorded and labelled.",DmHome.Category.MINING,(p,w,i)->{
        for(var kind:HollowsLandmark.values())w.toggle(kind.title,kind==HollowsLandmark.NUCLEUS?"Fixed, publicly known position.":null,()->HollowsStructures.shown(kind),()->HollowsStructures.shown(kind,!HollowsStructures.shown(kind)));
        i.note("Terrain patterns, NPC sightings and visited areas provide the records. A region visit is not a precise structure waypoint.");
    });}
    static void survey(){
        var previous=new ArrayList<>(HollowsStructures.records());
        DmStudio.show(()->new FormPage("Survey records","Landmarks discovered in this Crystal Hollows lobby.",DmHome.Category.MINING,(p,w,i)->{
            var records=HollowsStructures.records();
            if(records.isEmpty())w.note("Nothing recorded yet. Discovered landmarks appear here.");
            for(var r:records){w.header(r.label());w.note(r.where()+" · "+r.how());}
            i.button("Clear this survey",DmUi.Kind.SECONDARY,()->{HollowsStructures.resetSurvey();p.refresh();});
            i.note("(scan) = terrain pattern; (room) = Corleone room; (heard) = dialogue without coordinates.");
        }).ticker(p->{var now=HollowsStructures.records();if(!previous.equals(now)){previous.clear();previous.addAll(now);p.refresh();}}));
    }
}
