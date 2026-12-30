package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.*;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;

final class WordsPages {
    static void open(){DmStudio.show(ListPage::new);}
    static boolean contains(Screen screen){
        for(int depth=0;screen!=null&&depth<8;depth++){
            if(screen instanceof ListPage||screen instanceof Editor)return true;
            screen=screen instanceof DmStudio page?page.parent:null;
        }
        return false;
    }
    static final class ListPage extends FormPage {
        ListPage(){super("Word replacements","Rename and recolour displayed text. /dmwords",DmHome.Category.CHAT,(p,w,i)->{
        w.buttons("Add a rule",DmUi.Kind.PRIMARY,()->p.open(()->new Editor(new WordRule())),"Import /shwords",DmUi.Kind.SECONDARY,()->{Words.importSkyHanni();p.refresh();});
        w.header("Your rules ("+Words.rules().size()+"/128)");
        if(Words.rules().isEmpty())w.note("Add a rule or import your SkyHanni replacements. Nothing is sent to the server.");
        for(var r:Words.rules()){
            w.toggle(r.find,null,()->Words.rules().stream().anyMatch(x->x.id.equals(r.id)&&x.enabled),()->Words.toggleRule(r.id));
            w.link("Edit "+r.find,(r.removeText?"Remove matched text":r.replacement.isEmpty()?"Keep matched wording":r.replacement.replace('§','&'))+" · "+r.colour.name().toLowerCase(Locale.ROOT),null,()->p.open(()->new Editor(r)));
        }
        i.note("Changes are visual only. DM still reads the original item names, messages and scoreboard data.");
        i.note("SkyHanni's saved word rules stay untouched. Its filter is paused while DM is enabled; turning DM off restores it. Athen's nickname changer is left alone.");
        i.note("Longer phrases win at the same position. Equal-length rules use list order. Replacement text is never passed through the rules a second time.");
        if(!Words.status().isEmpty())i.note(Words.status());
    });feature(Words::enabled,Words::toggle);}
    }
    static final class Editor extends DmStudio {
        private static final String[] NAMES={"White","Cyan","Green","Blue","Purple","Pink","Red","Gold"};
        private static final int[] COLOURS={0xFFFFFF,0x55FFFF,0x55FF55,0x5555FF,0xAA55FF,0xFF2EB2,0xFF5555,0xFFAA00};
        final WordRule draft;private WordEngine previewEngine;private FormattedCharSequence preview;private boolean deleteConfirm;private String error="";
        Editor(WordRule saved){super("Edit word replacement",DmHome.Category.CHAT);draft=saved.copy();}
        @Override String subtitle(){return "Choose wording and colour. Apply saves; Back cancels.";}
        @Override String inspectorTitle(){return "Save rule";}
        @Override boolean compactDrawerDefaultOpen(){return true;}
        @Override int workTop(){return Math.min(52,Math.max(26,workH/4));}
        private void invalidate(){preview=null;previewEngine=null;}
        private void colour(int rgb){draft.rgb=rgb;draft.colour=WordRule.Colour.SOLID;invalidate();refresh();}
        @Override void build(){
            work.field("Find word or phrase",()->draft.find,256,s->!s.contains("\n")&&!s.contains("\r"),s->{draft.find=s;invalidate();});
            work.field("Replace with",()->draft.replacement,512,s->!s.contains("\n")&&!s.contains("\r"),s->{draft.replacement=s;draft.removeText=false;invalidate();});
            work.note("Empty replacement keeps the original wording. Use Remove matched text below if you want to hide it.");
            work.header("Colour: "+draft.colour.name().toLowerCase(Locale.ROOT));
            work.buttons("Original colours",draft.colour==WordRule.Colour.ORIGINAL?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{draft.colour=WordRule.Colour.ORIGINAL;invalidate();refresh();},"Rainbow",draft.colour==WordRule.Colour.RAINBOW?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{draft.colour=WordRule.Colour.RAINBOW;invalidate();refresh();});
            for(int k=0;k<COLOURS.length;k+=2){int a=k,b=k+1;work.buttons(NAMES[a],draft.colour==WordRule.Colour.SOLID&&draft.rgb==COLOURS[a]?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->colour(COLOURS[a]),NAMES[b],draft.colour==WordRule.Colour.SOLID&&draft.rgb==COLOURS[b]?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->colour(COLOURS[b]));}
            work.button("Mix a custom colour",DmUi.Kind.SECONDARY,()->ColorPage.open(this,"Word colour",draft.rgb,draft.replacement.isEmpty()?draft.find:draft.replacement,rgb->{draft.rgb=rgb;draft.colour=WordRule.Colour.SOLID;invalidate();refresh();}));
            work.field("Custom hex colour",()->DmUi.hex(draft.rgb),7,s->s.matches("#?[0-9a-fA-F]{6}"),s->{draft.rgb=DmUi.parseHex(s,draft.rgb);draft.colour=WordRule.Colour.SOLID;invalidate();});
            if(draft.colour==WordRule.Colour.RAINBOW)work.slider("Rainbow speed",.02,2,.02,()->draft.speed,v->{draft.speed=v;invalidate();},v->String.format(Locale.ROOT,"%.2f cycles/s",v));
            work.header("Matching");
            work.toggle("Remove matched text",null,()->draft.removeText,()->{draft.removeText=!draft.removeText;if(draft.removeText)draft.replacement="";invalidate();refresh();});
            work.toggle("Rule enabled",null,()->draft.enabled,()->{draft.enabled=!draft.enabled;invalidate();});
            work.toggle("Case sensitive",null,()->draft.caseSensitive,()->{draft.caseSensitive=!draft.caseSensitive;invalidate();});
            work.toggle("Whole words",null,()->draft.wholeWord,()->{draft.wholeWord=!draft.wholeWord;invalidate();});
            inspector.button("Apply rule",DmUi.Kind.PRIMARY,()->{if(Words.put(draft))back();else{error=Words.status();refresh();}});
            inspector.button("Cancel",DmUi.Kind.SECONDARY,this::back);
            inspector.button(deleteConfirm?"Confirm delete":"Delete rule",DmUi.Kind.SECONDARY,()->{if(deleteConfirm){Words.remove(draft.id);back();}else{deleteConfirm=true;refresh();}});
            inspector.note("No formatting codes needed: choose a named colour or Rainbow. The preview uses your current font.");
            if(!error.isEmpty())inspector.note(error);
        }
        @Override void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){
            if(preview==null){var example=draft.copy();example.enabled=true;previewEngine=new WordEngine(List.of(example));String original=draft.find.isEmpty()?"Your preview":draft.find;var text=previewEngine.text(FormattedText.of(original),Style.EMPTY);preview=WordEngine.ordered(text,t->Language.getInstance().getVisualOrder(t));}
            int h=Math.max(18,workTop()-5);g.enableScissor(workX,workY,workX+workW,workY+h);
            try{DmUi.round(g,workX,workY,workW,h,DmUi.PANEL);DmUi.text(g,"LIVE PREVIEW",workX+8,workY+5,DmUi.FAINT);float scale=(float)Math.min(1.4,Math.max(.1,(workW-16d)/Math.max(1,DmUi.font().width(preview))));var pose=g.pose();pose.pushMatrix();try{pose.translate(workX+8,workY+17);pose.scale(scale,scale);g.text(DmUi.font(),preview,0,0,0xFFFFFFFF,true);}finally{pose.popMatrix();}}finally{g.disableScissor();}
        }
    }
}
