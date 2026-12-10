package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.lang.reflect.*;
import java.util.*;

/** Exposes the installed Ionic Slayer helpers without duplicating item-use automation. */
final class IonicSlayerControls {
    record Feature(String name,String path,String description) {}
    static final List<Feature> FEATURES=List.of(
        new Feature("Boss ESP","BossESP","Ionic's original boss outline and tracer"),
        new Feature("Miniboss ESP","MinibossESP","Ionic's original miniboss outline and tracer"),
        new Feature("Anti-boss grief","AntiBossGrief","Avoid attacking another player's Slayer boss"),
        new Feature("Auto daggers","AutoDaggers","Ionic's Blaze dagger/attunement helper"),
        new Feature("Auto Soulcry","AutoSoulcry","Ionic's katana Soulcry helper"),
        new Feature("Auto Twilight","AutoTwilight","Ionic's Twilight poison helper"),
        new Feature("Auto deployable","deployable.impl.AutoDeployable","Ionic's deployable helper"));
    private static Object module(Feature feature){return SlayerReflect.singleton("ionic","foo.starred.ionic.module.impl.slayer."+feature.path);}
    static Boolean enabled(Feature feature){Object config=SlayerReflect.get(module(feature),"getConfig");Object value=SlayerReflect.get(config,"getValue");return value instanceof Boolean b?b:null;}
    static boolean toggle(Feature feature){
        Object config=SlayerReflect.get(module(feature),"getConfig");Object state=SlayerReflect.get(config,"getState");Boolean current=enabled(feature);
        if(current==null||state==null)return false;
        try{state.getClass().getMethod("setValue",Object.class).invoke(state,!current);return true;}
        catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return false;}
    }
    static void disableOriginalHighlights(){
        for(var feature:FEATURES.subList(0,2))if(Boolean.TRUE.equals(enabled(feature)))toggle(feature);
        Object athen=SlayerReflect.singleton("athen","foo.starred.athen.modules.impl.slayer.SlayerHighlights");
        Object state=SlayerReflect.get(SlayerReflect.get(athen,"getConfig"),"getState");
        if(state!=null)try{state.getClass().getMethod("setValue",Object.class).invoke(state,false);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
    }
    static void openSettings(){
        Object ui=SlayerReflect.singleton("ionic","foo.starred.ionic.config.ui.ConfigUI");
        if(ui instanceof Screen screen)Minecraft.getInstance().schedule(()->Minecraft.getInstance().gui.setScreen(screen));
        else DmChat.send("Ionic's settings are unavailable in this instance.");
    }
}
