package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.function.IntConsumer;

/**
 * Shared colour picker. Edits a draft; nothing is saved until Apply. Back discards the draft and
 * returns to the page that opened it. The preview shows the sample in the chosen colour.
 */
final class ColorPage extends DmStudio {
    private static final int[] PRESETS={0xB88CFF,0x69DCEC,0x91E9B0,0xFFD36A,0xFF7B7B,0xFF2EB2,0x1DB954,0xFFFFFF};
    private float sampleScale;
    private final int saved;private int draft;private final IntConsumer apply;private final String sample;
    ColorPage(String title,int current,String sample,DmHome.Category section,IntConsumer apply){super(title,section);this.saved=current&0xFFFFFF;this.draft=saved;this.apply=apply;this.sample=sample;}
    static void open(DmStudio from,String title,int current,String sample,IntConsumer apply){from.open(()->new ColorPage(title,current,sample,from.section,apply));}
    int draft(){return draft;}
    void draft(int rgb){draft=rgb&0xFFFFFF;}
    @Override String subtitle(){return "Pick a preset or mix your own. Apply saves it.";}
    @Override String inspectorTitle(){return "Colour";}
    @Override boolean compactDrawerDefaultOpen(){return true;}
    @Override int workTop(){return DmLibraryLayout.colorPreviewTop(workH);}
    @Override void build(){
        int previewH=Math.max(0,workTop()-6),box=Math.min(48,Math.max(0,previewH-16));
        sampleScale=DmLibraryLayout.sampleScale(DmUi.boldWidth(sample),workW-box-26,previewH-30);
        var w=work;
        w.header("Presets");
        w.add(22,null,(x,y,width)->{
            var parts=new ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
            for(int i=0;i<PRESETS.length;i++){int rgb=PRESETS[i];parts.add(new DmUi.Swatch(x+i*22,y+3,16,rgb,()->draft,c->{draft(c);layoutForms();}));}
            return new Form.Group(parts);
        },0,true);
        w.header("Mix");
        w.slider("Red",0,255,1,()->(draft>>16)&255,v->draft=(draft&0x00FFFF)|((int)v<<16),v->String.valueOf((int)v));
        w.slider("Green",0,255,1,()->(draft>>8)&255,v->draft=(draft&0xFF00FF)|((int)v<<8),v->String.valueOf((int)v));
        w.slider("Blue",0,255,1,()->draft&255,v->draft=(draft&0xFFFF00)|(int)v,v->String.valueOf((int)v));
        var f=inspector;
        f.field("Hex",()->DmUi.hex(draft),7,s->s.trim().matches("#?[0-9a-fA-F]{6}"),s->{draft=DmUi.parseHex(s,draft);});
        f.custom(26,(g,x,y,width,mx,my)->{
            DmUi.text(g,"Saved",x,y+2,DmUi.FAINT);DmUi.round(g,x+40,y,14,12,0xFF000000|saved);DmUi.text(g,DmUi.hex(saved),x+60,y+2,DmUi.MUTED);
            DmUi.text(g,"New",x,y+15,DmUi.FAINT);DmUi.round(g,x+40,y+13,14,12,0xFF000000|draft);DmUi.text(g,DmUi.hex(draft),x+60,y+15,DmUi.TEXT);
        });
        f.button("Apply colour",DmUi.Kind.PRIMARY,()->{apply.accept(draft);back();});
        f.button("Cancel",DmUi.Kind.SECONDARY,this::back);
    }
    @Override void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){
        int x=workX,y=workY+2,w=workW,h=Math.max(0,workTop()-6);
        if(h<20)return;
        int box=Math.min(48,Math.max(0,h-16)),tx=x+box+18;
        g.enableScissor(x,y,x+w,y+h);
        DmUi.round(g,x,y,w,h,DmUi.PANEL);
        DmUi.round(g,x+8,y+8,box,box,0xFF000000|draft);
        if(sampleScale>0){
            var pose=g.pose();pose.pushMatrix();pose.translate(tx,y+8);pose.scale(sampleScale,sampleScale);
            g.text(DmUi.font(),Component.literal(sample).withStyle(s->s.withBold(true).withColor(draft)),0,0,0xFFFFFFFF,true);
            pose.popMatrix();
        }
        DmUi.text(g,DmUi.hex(draft),tx,y+h-12,DmUi.MUTED);
        g.disableScissor();
    }
}
