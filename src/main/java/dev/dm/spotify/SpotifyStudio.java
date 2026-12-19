package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;

/**
 * Spotify HUD editor. Edits a draft {@link SpotifyLook.Look}; the in-game HUD keeps the saved look
 * until Apply. Presets are thumbnails drawn by the real renderer. Compare splits the preview into
 * the saved HUD (Before) and the draft (After) with a draggable divider. Leaving with unsaved
 * changes asks whether to apply or discard them.
 */
final class SpotifyStudio extends HudStudio {
    private static final class Holder { SpotifyLook.Look look; Holder(SpotifyLook.Look look){this.look=look;} }
    private final Holder h;
    private boolean compare,splitDrag,confirm;
    private double split=.5;
    private int tab;
    private Runnable pendingLeave;
    private String colorsText;

    private SpotifyStudio(Holder h){super(model(h),DmHome.Category.SPOTIFY);this.h=h;this.colorsText=h.look.colors();}
    static void open(){show(()->new SpotifyStudio(new Holder(SpotifyHud.saved())));}
    SpotifyLook.Look draft(){return h.look;}
    boolean dirty(){return !h.look.equals(SpotifyHud.saved());}
    boolean comparing(){return compare;}

    /** A model that saves straight away, for the all-HUD editor. */
    static Model live(){return model(new Holder(SpotifyHud.saved()),true);}
    private static Model model(Holder h){return model(h,false);}
    private static Model model(Holder h,boolean live){
        return new Model(){
            public String title(){return "Spotify HUD";}
            public String subtitle(){return "Classic is your original HUD; Compact and Detailed are optional.";}
            SpotifyHud.Content c(){return SpotifyHud.content(h.look,true);}
            public int[] bounds(int w,int hh){return SpotifyHud.bounds(h.look,c(),w,hh);}
            public void moveTo(double left,double top,int w,int hh){
                var b=bounds(w,hh);var l=h.look;
                double ny=Math.max(0,Math.min(top,hh-b[3]))/Math.max(1,hh);
                boolean keepY=l.centerY()&&Math.abs(top-b[1])<3;
                h.look=l.position(Math.max(0,Math.min(left,w-b[2]))/Math.max(1,w),keepY?(double)b[1]/Math.max(1,hh):ny).centered(l.centerX(),keepY);
            }
            public double scale(){return h.look.scale();}
            public void scale(double v){h.look=h.look.scale(v);}
            public double scaleStep(){return 1.0/Math.max(1,Minecraft.getInstance().getWindow().getGuiScale());}
            public String scaleText(){return String.format(Locale.ROOT,"%.0f%%",SpotifyHud.renderScale(h.look)*100);}
            public boolean centerX(){return h.look.centerX();}
            public void centerX(boolean on,int w,int hh){var b=bounds(w,hh);h.look=h.look.position((double)b[0]/Math.max(1,w),(double)b[1]/Math.max(1,hh)).centered(on,h.look.centerY());}
            public boolean canCenterY(){return true;}
            public boolean centerY(){return h.look.centerY();}
            public void centerY(boolean on,int w,int hh){var b=bounds(w,hh);h.look=h.look.position((double)b[0]/Math.max(1,w),(double)b[1]/Math.max(1,hh)).centered(h.look.centerX(),on);}
            public void reset(){h.look=h.look.position(null,null).scale(1).centered(false,false);}
            public void draw(GuiGraphicsExtractor g){SpotifyHud.draw(g,h.look,c());}
            public void save(){if(live&&!h.look.equals(SpotifyHud.saved()))SpotifyHud.apply(h.look);} // Studio: draft only, Apply saves.
        };
    }

    // ---- layout ---------------------------------------------------------------------------------
    private boolean presetStrip(){return workH>=170;}
    private int stripH(){return presetStrip()?62:0;}
    private int toolbarH(){return workW<180?40:20;}
    @Override int[] stageArea(){int top=workY+toolbarH()+4;return new int[]{workX,top,workW,Math.max(1,workY+workH-top-stripH()-(presetStrip()?6:0))};}
    private final DmStage before=new DmStage();
    private static final int COMPARE_GAP=12;
    /** Compare shows two complete previews: saved HUD (Before) and draft (After); the edit side is draggable. */
    private void layoutStages(){
        if(fullSize){stage.layout(0,0,width,height,width,height);return;}
        int[] a=stageArea();
        if(!compare){stage.layout(a[0],a[1],a[2],a[3],width,height);return;}
        int left=(int)Math.round((a[2]-COMPARE_GAP)*split);
        before.layout(a[0],a[1],left,a[3],width,height);
        stage.layout(a[0]+left+COMPARE_GAP,a[1],a[2]-left-COMPARE_GAP,a[3],width,height);
    }
    int dividerX(){int[] a=stageArea();return a[0]+(int)Math.round((a[2]-COMPARE_GAP)*split)+COMPARE_GAP/2;}
    @Override String inspectorTitle(){return "Appearance";}

    @Override void build(){
        if(confirm){
            int cx=width/2,cy=height/2;
            widget(new DmUi.Button(cx-114,cy+12,74,18,"Apply",DmUi.Kind.PRIMARY,()->{if(SpotifyHud.apply(h.look))leave();}));
            widget(new DmUi.Button(cx-36,cy+12,74,18,"Discard",DmUi.Kind.SECONDARY,()->{h.look=SpotifyHud.saved();leave();}));
            widget(new DmUi.Button(cx+42,cy+12,74,18,"Keep editing",DmUi.Kind.GHOST,()->{confirm=false;pendingLeave=null;refresh();}));
            return;
        }
        if(fullSize){super.build();return;}
        placementButton(workX,workY,Math.min(workW,104));
        // Comparison stays beside placement, or moves to a second row in narrow windows.
        widget(new DmUi.Button(workW<180?workX:workX+110,workY+(workW<180?20:0),Math.min(64,workW),18,compare?"Comparing":"Compare",compare?"◧":"◨",compare?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{compare=!compare;refresh();}));
        if(presetStrip()){
            int n=SpotifyLook.Preset.values().length,gap=6,w=(workW-gap*(n-1))/n,y=workY+workH-stripH();
            for(int i=0;i<n;i++){var p=SpotifyLook.Preset.values()[i];widget(new PresetCard(workX+i*(w+gap),y,w,stripH()-12,p));}
        }
        var f=inspector;
        f.add(22,null,(x,y,w)->new DmUi.Tabs(x,y+1,w,List.of("Layout","Style"),()->tab,t->{tab=t;refresh();}),0,true);
        if(tab==0){
            f.choice("Preset",List.of(SpotifyLook.Preset.values()),()->h.look.preset(),p->{h.look=h.look.preset(p);refresh();},p->p.label);
            positionControls(f);
        }else{
            f.header("Text");
            f.choice("Font",List.of(SpotifyLook.Typeface.values()),()->h.look.cursive()?SpotifyLook.Typeface.CHANCERY:SpotifyLook.Typeface.MINECRAFT,
                t->{h.look=h.look.cursive(t==SpotifyLook.Typeface.CHANCERY);refresh();},t->t.label);
            f.header("Background");
            f.toggle("Dark background",null,()->h.look.background(),()->{h.look=h.look.background(!h.look.background());});
            f.slider("Opacity",0,1,.01,()->h.look.opacity(),v->h.look=h.look.opacity(v),v->Math.round(v*100)+"%");
            f.header("Card");
            boolean card=h.look.preset()!=SpotifyLook.Preset.CLASSIC;
            f.toggle("Album artwork",card?"Square cover, or a tile if none.":"Compact and Detailed only.",()->h.look.art(),()->{h.look=h.look.art(!h.look.art());});
            f.toggle("Progress bar",card?"Shown when Spotify reports a length.":"Compact and Detailed only.",()->h.look.progress(),()->{h.look=h.look.progress(!h.look.progress());});
            f.header("Lyrics");
            f.toggle("Synced lyrics","One timed line beneath the song.",()->h.look.lyrics(),()->{h.look=h.look.lyrics(!h.look.lyrics());});
            f.toggle("Karaoke highlighting","Highlight the words as they are sung.",()->h.look.karaoke(),()->{h.look=h.look.karaoke(!h.look.karaoke());});
            f.toggle("Estimate missing word timing","~ marks an approximate line sweep.",()->h.look.estimateWords(),()->{h.look=h.look.estimateWords(!h.look.estimateWords());});
            f.toggle("Animate line changes","Fade/slide when karaoke is off.",()->h.look.lyricAnimation(),()->{h.look=h.look.lyricAnimation(!h.look.lyricAnimation());});
            f.slider("Lyric timing offset",-3000,3000,50,()->h.look.lyricOffsetMs(),v->h.look=h.look.lyricOffset(v),v->String.format(Locale.ROOT,"%+.0f ms",v));
            f.note("Real word timings are preferred. ~ marks estimated highlighting for line-only lyrics. Turn estimation off to keep untimed words neutral. Positive offset advances lyrics.");
            f.note("The editor uses a sample line when lyrics are unavailable. Apply to enable live lookup.");
            f.custom(14,(g,x,y,w,mx,my)->DmUi.text(g,DmUi.fit(SpotifyLyrics.status(),w),x,y+2,DmUi.FAINT));
            f.header("Tag colours");
            f.choice("Mode",List.of(SpotifyLook.Mode.values()),()->h.look.mode(),m->{
                var cols=h.look.colors();
                if(m==SpotifyLook.Mode.Flow){int[] p=h.look.palette();cols=DmUi.hex(p[0])+" "+DmUi.hex(p.length>1?p[1]:0xFFFFFF);}
                h.look=h.look.style(m,cols);colorsText=cols;refresh();},m->m.name());
            if(h.look.mode()!=SpotifyLook.Mode.Rainbow)f.field(h.look.mode()==SpotifyLook.Mode.Flow?"Two hex colours":"Hex colours",()->colorsText,2048,this::validColors,s->{colorsText=s;h.look=h.look.style(h.look.mode(),s.trim());});
            f.custom(16,(g,x,y,w,mx,my)->{for(int i=0;i<Math.min(12,w/12);i++){int c=SpotifyHud.color(h.look,i*0.25);g.fill(x+i*12,y+3,x+i*12+10,y+13,c);}});
        }
    }
    @Override int inspectorFooter(){return fullSize||confirm||!inspectorOpen?0:38;}
    @Override void afterBuild(){
        super.afterBuild();layoutStages();
        if(inspectorFooter()==0)return;
        int x=inspX+8,w=inspW-16,y=inspY+inspH-26;
        widget(new DmUi.Button(x,y,(w-4)/2,18,"Apply",DmUi.Kind.PRIMARY,()->{SpotifyHud.apply(h.look);refresh();}));
        widget(new DmUi.Button(x+(w-4)/2+4,y,w-(w-4)/2-4,18,"Revert",DmUi.Kind.SECONDARY,()->{h.look=SpotifyHud.saved();colorsText=h.look.colors();refresh();}));
    }
    @Override void drawOverlay(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(inspectorFooter()==0)return;
        DmUi.text(g,dirty()?"● Unsaved changes":"✓ Matches your saved HUD",inspX+8,inspY+inspH-38,dirty()?DmUi.WARN:DmUi.OK);
    }
    private boolean validColors(String s){
        try{int[] c=SpotifyHud.parse(s);return h.look.mode()!=SpotifyLook.Mode.Flow||c.length==2;}catch(IllegalArgumentException e){return false;}
    }

    // ---- drawing --------------------------------------------------------------------------------
    @Override void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){
        var content=SpotifyHud.content(h.look,true);
        String state=content.sample()?"Sample song · start Spotify to preview your track":"Live: "+content.title();
        if(workW>290)DmUi.text(g,DmUi.fit(state,workW-188),workX+184,workY+5,DmUi.FAINT);
        if(!compare){super.drawWorkspace(g,mx,my,delta);}
        else{
            var saved=SpotifyHud.saved();
            before.full(g,gr->SpotifyHud.draw(gr,saved,SpotifyHud.content(saved,true)));
            stage.full(g,gr->SpotifyHud.draw(gr,h.look,content));
            stage.box(g,SpotifyHud.bounds(h.look,content,width,height),DmUi.PINK);
            DmStage.tag(g,"Before · saved",before.x+4,before.y+4);DmStage.tag(g,"After · editing",stage.x+4,stage.y+4);
            int dx=dividerX(),top=Math.min(before.y,stage.y),bottom=Math.max(before.y+before.h,stage.y+stage.h),cy=(top+bottom)/2;
            g.fill(dx,top,dx+1,bottom,splitDrag||Math.abs(mx-dx)<=6&&my>=top&&my<=bottom?DmUi.PINK:0x66FFFFFF);
            DmUi.round(g,dx-8,cy-7,17,14,0xFFFFFFFF);DmUi.text(g,"‹›",dx-5,cy-3,0xFF16171C);
        }
        if(presetStrip()){
            int y=workY+workH-12;
            for(var w:children())if(w instanceof PresetCard p)DmUi.centered(g,p.preset.label,p.getX()+p.getWidth()/2,y+2,p.preset==h.look.preset()?DmUi.TEXT:DmUi.MUTED);
        }
    }
    @Override boolean chromeless(){return confirm||super.chromeless();}
    @Override void drawChromeless(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!confirm){super.drawChromeless(g,mx,my,delta);return;}
        int cx=width/2,cy=height/2;
        g.fill(0,0,width,height,DmUi.BG);
        DmUi.round(g,cx-124,cy-30,248,68,DmUi.PANEL);DmUi.roundOutline(g,cx-124,cy-30,248,68,DmUi.LINE);
        DmUi.bold(g,"Apply your Spotify HUD changes?",cx-114,cy-20,DmUi.TEXT);
        DmUi.text(g,"Unapplied edits are lost if you discard them.",cx-114,cy-6,DmUi.MUTED);
    }
    @Override boolean beforeLeave(Runnable leave){
        if(!dirty())return true;
        pendingLeave=leave;confirm=true;refresh();return false;
    }
    private void leave(){var go=pendingLeave;confirm=false;pendingLeave=null;if(go!=null)go.run();}

    // ---- input ----------------------------------------------------------------------------------
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(confirm)return super.mouseClicked(e,twice);
        if(compare&&!fullSize&&e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&Math.abs(e.x()-dividerX())<=6){int[] a=stageArea();if(e.y()>=a[1]&&e.y()<=a[1]+a[3]){splitDrag=true;return true;}}
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(splitDrag){int[] a=stageArea();split=Math.max(.25,Math.min(.75,(e.x()-a[0])/(double)Math.max(1,a[2])));layoutStages();return true;}
        return super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){if(splitDrag){splitDrag=false;return true;}return super.mouseReleased(e);}

    /** Preset thumbnail: the real renderer drawing a sample in that preset, fitted to the card. */
    private final class PresetCard extends DmUi.Control {
        final SpotifyLook.Preset preset;
        PresetCard(int x,int y,int w,int hh,SpotifyLook.Preset preset){super(x,y,w,hh,Component.literal(preset.label+" preset"));this.preset=preset;}
        @Override void press(){h.look=h.look.preset(preset);refresh();}
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            boolean on=h.look.preset()==preset;int x=getX(),y=getY(),w=getWidth(),hh=getHeight();
            DmUi.round(g,x,y,w,hh,hot()?DmUi.RAISED_HI:DmUi.RAISED);
            if(on){DmUi.roundOutline(g,x,y,w,hh,DmUi.PINK);DmUi.roundOutline(g,x+1,y+1,w-2,hh-2,DmUi.PINK_SOFT);}
            else if(isFocused())DmUi.roundOutline(g,x,y,w,hh,DmUi.PINK_SOFT);
            var look=h.look.preset(preset).scale(1).position(null,null).centered(false,false);
            var c=SpotifyHud.content(look,true);
            int[] s=SpotifyHud.size(look,c,width);double k=SpotifyHud.renderScale(look);
            float fit=(float)Math.min((w-18)/(s[0]*k+6),(hh-10)/(s[1]*k+6));fit=Math.min(fit,1.3f);
            float dw=(float)(s[0]*k*fit),dh=(float)(s[1]*k*fit);
            g.enableScissor(x+2,y+2,x+w-2,y+hh-2);
            var pose=g.pose();pose.pushMatrix();pose.translate(x+(w-dw)/2,y+(hh-dh)/2);pose.scale(fit,fit);
            try{SpotifyHud.drawAt(g,look,c,0,0,width);}catch(RuntimeException ignored){}
            pose.popMatrix();g.disableScissor();
            if(on){DmUi.round(g,x+w-11,y+3,8,8,DmUi.PINK);DmUi.text(g,"✓",x+w-10,y+3,0xFF1A0612);}
        }
    }
}
