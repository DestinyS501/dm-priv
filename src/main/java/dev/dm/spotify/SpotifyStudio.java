package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;

/**
 * Spotify HUD editor. Edits a draft {@link SpotifyLook.Look}; the in-game HUD keeps the saved look
 * until Apply. Presets are thumbnails drawn by the real renderer. The HUD itself appears only on
 * request: Compare shows the saved HUD (Before) and the draft (After) with a draggable divider,
 * and Move & resize edits the draft full-screen. Leaving with unsaved changes asks first.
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

    private static Model model(Holder h){
        return new Model(){
            public String title(){return "Spotify HUD";}
            public String subtitle(){return "Choose a layout; Glass adds a customizable frosted music card.";}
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
            public double scaleStep(){return h.look.preset()==SpotifyLook.Preset.GLASS?.025:1.0/Math.max(1,Minecraft.getInstance().getWindow().getGuiScale());}
            public String scaleText(){return String.format(Locale.ROOT,"%.0f%%",SpotifyHud.renderScale(h.look)*100);}
            public boolean centerX(){return h.look.centerX();}
            public void centerX(boolean on,int w,int hh){var b=bounds(w,hh);h.look=h.look.position((double)b[0]/Math.max(1,w),(double)b[1]/Math.max(1,hh)).centered(on,h.look.centerY());}
            public boolean canCenterY(){return true;}
            public boolean centerY(){return h.look.centerY();}
            public void centerY(boolean on,int w,int hh){var b=bounds(w,hh);h.look=h.look.position((double)b[0]/Math.max(1,w),(double)b[1]/Math.max(1,hh)).centered(h.look.centerX(),on);}
            public void reset(){h.look=h.look.position(null,null).scale(1).centered(false,false);}
            public void draw(GuiGraphicsExtractor g){SpotifyHud.draw(g,h.look,c());}
            public void save(){} // Draft only: Apply saves.
        };
    }

    // ---- layout ---------------------------------------------------------------------------------
    // The HUD itself is drawn only on request: Compare shows saved vs draft above the settings,
    // and Move & resize edits the draft full-screen. Preset thumbnails are always available.
    private int previewH(){return compare?Math.max(0,Math.min(112,workH/2)):0;}
    @Override int workTop(){return fullSize||confirm?0:previewH()+(compare?6:0);}
    private final DmStage before=new DmStage();
    private static final int COMPARE_GAP=12;
    private int[] previewArea(){return new int[]{workX,workY,workW-DmStudio.Form.GUTTER,Math.max(1,previewH())};}
    /** Compare shows two complete previews: saved HUD (Before) and draft (After). */
    private void layoutStages(){
        if(fullSize){stage.layout(0,0,width,height,width,height);return;}
        if(!compare)return;
        int[] a=previewArea();
        int left=(int)Math.round((a[2]-COMPARE_GAP)*split);
        before.layout(a[0],a[1],left,a[3],width,height);
        stage.layout(a[0]+left+COMPARE_GAP,a[1],a[2]-left-COMPARE_GAP,a[3],width,height);
    }
    int dividerX(){int[] a=previewArea();return a[0]+(int)Math.round((a[2]-COMPARE_GAP)*split)+COMPARE_GAP/2;}
    @Override String inspectorTitle(){return "Draft";}

    @Override void build(){
        if(confirm){
            int cx=width/2,cy=height/2;
            widget(new DmUi.Button(cx-114,cy+12,74,18,"Apply",DmUi.Kind.PRIMARY,()->{if(SpotifyHud.apply(h.look))leave();}));
            widget(new DmUi.Button(cx-36,cy+12,74,18,"Discard",DmUi.Kind.SECONDARY,()->{h.look=SpotifyHud.saved();leave();}));
            widget(new DmUi.Button(cx+42,cy+12,74,18,"Keep editing",DmUi.Kind.GHOST,()->{confirm=false;pendingLeave=null;refresh();}));
            return;
        }
        if(fullSize){super.build();return;}
        var f=work;boolean glass=h.look.preset()==SpotifyLook.Preset.GLASS;
        placementRow(f);
        f.toggle("Compare preview","Saved HUD beside your draft, above these settings.",()->compare,()->{compare=!compare;refresh();});
        int n=SpotifyLook.Preset.values().length;
        f.add(60,(g,x,y,w,mx,my)->{
            int gap=6,cw=(w-gap*(n-1))/n;
            for(int i=0;i<n;i++){var p=SpotifyLook.Preset.values()[i];DmUi.centered(g,DmUi.fit(p.label,cw),x+i*(cw+gap)+cw/2,y+49,p==h.look.preset()?DmUi.TEXT:DmUi.MUTED);}
        },(x,y,w)->{
            int gap=6,cw=(w-gap*(n-1))/n;var cards=new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
            for(int i=0;i<n;i++)cards.add(new PresetCard(x+i*(cw+gap),y+2,cw,44,SpotifyLook.Preset.values()[i]));
            return new DmStudio.Form.Group(cards);
        },0,true);
        var tabs=glass?List.of("Layout","Style","Lyrics"):List.of("Layout","Style");
        if(tab>=tabs.size())tab=0;
        f.add(22,null,(x,y,w)->new DmUi.Tabs(x,y+1,w,tabs,()->tab,t->{tab=t;refresh();}),0,true);
        if(tab==0){
            f.choice("Preset",List.of(SpotifyLook.Preset.values()),()->h.look.preset(),p->{h.look=h.look.preset(p);refresh();},p->p.label);
            f.header("Position & size");
            positionControls(f);
            if(glass){
                f.header("Card layout");
                f.slider("Card width",200,480,1,()->h.look.glass().width(),v->h.look=h.look.glass(h.look.glass().width(v)),v->Math.round(v)+" px");
                cardSettings(f);
                f.toggle("Artist line",null,()->h.look.glass().artist(),()->h.look=h.look.glass(h.look.glass().artist(!h.look.glass().artist())));
                f.toggle("Elapsed / total time",null,()->h.look.glass().timestamps(),()->h.look=h.look.glass(h.look.glass().timestamps(!h.look.glass().timestamps())));
                f.toggle("Now-playing dot","At the album cover's corner.",()->h.look.glass().statusDot(),()->h.look=h.look.glass(h.look.glass().statusDot(!h.look.glass().statusDot())));
            }
        }else if(glass&&tab==2){
            lyricSettings(f);paletteSettings(f);
        }else{
            f.header("Text");
            var fonts=glass?List.of(SpotifyLook.Typeface.values()):List.of(SpotifyLook.Typeface.CHANCERY,SpotifyLook.Typeface.MINECRAFT);
            f.choice("Font",fonts,()->glass&&h.look.glass().cleanFont()?SpotifyLook.Typeface.CLEAN:h.look.cursive()?SpotifyLook.Typeface.CHANCERY:SpotifyLook.Typeface.MINECRAFT,
                t->{h.look=h.look.cursive(t==SpotifyLook.Typeface.CHANCERY);if(glass)h.look=h.look.glass(h.look.glass().cleanFont(t==SpotifyLook.Typeface.CLEAN));refresh();},t->t.label);
            f.header("Background");
            f.toggle(glass?"Glass background":"Dark background",null,()->h.look.background(),()->h.look=h.look.background(!h.look.background()));
            f.slider("Opacity",0,1,.01,()->h.look.opacity(),v->h.look=h.look.opacity(v),v->Math.round(v*100)+"%");
            if(glass)glassSettings(f);
            else{cardSettings(f);lyricSettings(f);paletteSettings(f);}
        }
        inspector.note("Edits here are a draft. Your in-game HUD keeps the saved look until Apply. Revert restores the saved look; leaving with unapplied edits asks first.");
        var content=SpotifyHud.content(h.look,true);
        inspector.note(content.sample()?"Preview uses a sample song until Spotify is playing.":"Previewing your current track.");
    }
    private void cardSettings(DmStudio.Form f){
            f.header("Card");
            boolean card=h.look.preset()!=SpotifyLook.Preset.CLASSIC;
            f.toggle("Album artwork",card?"Square cover, or a tile if none.":"Card layouts only.",()->h.look.art(),()->{h.look=h.look.art(!h.look.art());});
            f.toggle("Progress bar",card?"Shown when Spotify reports a length.":"Card layouts only.",()->h.look.progress(),()->{h.look=h.look.progress(!h.look.progress());});
    }
    private void lyricSettings(DmStudio.Form f){
            f.header("Lyrics");
            f.toggle("Synced lyrics","One timed line beneath the song.",()->h.look.lyrics(),()->{h.look=h.look.lyrics(!h.look.lyrics());});
            f.toggle("Karaoke highlighting","Highlight the words as they are sung.",()->h.look.karaoke(),()->{h.look=h.look.karaoke(!h.look.karaoke());});
            f.toggle("Estimate missing word timing","~ marks an approximate line sweep.",()->h.look.estimateWords(),()->{h.look=h.look.estimateWords(!h.look.estimateWords());});
            f.toggle("Animate line changes","Fade/slide when karaoke is off.",()->h.look.lyricAnimation(),()->{h.look=h.look.lyricAnimation(!h.look.lyricAnimation());});
            f.slider("Lyric timing offset",-3000,3000,50,()->h.look.lyricOffsetMs(),v->h.look=h.look.lyricOffset(v),v->String.format(Locale.ROOT,"%+.0f ms",v));
            f.note("Real word timings are preferred. ~ marks estimated highlighting for line-only lyrics. Turn estimation off to keep untimed words neutral. Positive offset advances lyrics.");
            f.note("The editor uses a sample line when lyrics are unavailable. Apply to enable live lookup.");
            f.custom(14,(g,x,y,w,mx,my)->DmUi.text(g,DmUi.fit(SpotifyLyrics.status(),w),x,y+2,DmUi.FAINT));
    }
    private void paletteSettings(DmStudio.Form f){
            f.header(h.look.preset()==SpotifyLook.Preset.GLASS?"Lyric colours":"Tag colours");
            f.choice("Mode",List.of(SpotifyLook.Mode.values()),()->h.look.mode(),m->{
                var cols=h.look.colors();
                if(m==SpotifyLook.Mode.Flow){int[] p=h.look.palette();cols=DmUi.hex(p[0])+" "+DmUi.hex(p.length>1?p[1]:0xFFFFFF);}
                h.look=h.look.style(m,cols);colorsText=cols;refresh();},m->m.name());
            if(h.look.mode()!=SpotifyLook.Mode.Rainbow)f.field(h.look.mode()==SpotifyLook.Mode.Flow?"Two hex colours":"Hex colours",()->colorsText,2048,this::validColors,s->{colorsText=s;h.look=h.look.style(h.look.mode(),s.trim());});
            f.custom(16,(g,x,y,w,mx,my)->{for(int i=0;i<Math.min(12,w/12);i++){int c=SpotifyHud.color(h.look,i*0.25);g.fill(x+i*12,y+3,x+i*12+10,y+13,c);}});
    }
    private void glassSettings(DmStudio.Form f){
        f.header("Glass card");
        f.slider("Text size",10,20,.25,()->h.look.glass().textSize(),v->h.look=h.look.glass(h.look.glass().textSize(v)),v->String.format(Locale.ROOT,"%.1f px",v));
        f.slider("Corner radius",0,32,.5,()->h.look.glass().corners(),v->h.look=h.look.glass(h.look.glass().corners(v)),v->Math.round(v)+" px");
        f.slider("Blur strength",0,18,.5,()->h.look.glass().blur(),v->h.look=h.look.glass(h.look.glass().blur(v)),v->v==0?"Off":String.format(Locale.ROOT,"%.1f",v));
        f.note("Blur 0 disables the blur pass. Turn off the shadow too for the lightest glass style.");
        f.toggle("Soft shadow",null,()->h.look.glass().shadow(),()->h.look=h.look.glass(h.look.glass().shadow(!h.look.glass().shadow())));
        f.slider("Border opacity",0,1,.01,()->h.look.glass().border(),v->h.look=h.look.glass(h.look.glass().border(v)),v->Math.round(v*100)+"%");
        f.header("Card colours");
        f.toggle("Match album colours","Updated once when the cover changes.",()->h.look.glass().albumColors(),()->h.look=h.look.glass(h.look.glass().albumColors(!h.look.glass().albumColors())));
        f.field("Custom gradient · two hex colours",()->h.look.glass().gradient(),40,v->validHex(v,2),v->h.look=h.look.glass(h.look.glass().gradient(v)));
        f.slider("Colour strength",0,1,.01,()->h.look.glass().tint(),v->h.look=h.look.glass(h.look.glass().tint(v)),v->Math.round(v*100)+"%");
        f.field("Title / artist colours",()->h.look.glass().textColors(),40,v->validHex(v,2),v->h.look=h.look.glass(h.look.glass().textColors(v)));
        f.field("Progress colour",()->h.look.glass().progressColor(),10,v->validHex(v,1),v->h.look=h.look.glass(h.look.glass().progressColor(v)));
        f.button("Reset glass appearance",DmUi.Kind.SECONDARY,()->{h.look=h.look.glass(SpotifyGlassStyle.DEFAULT);refresh();});
    }
    private static boolean validHex(String value,int count){try{return SpotifyLook.colors(value).length==count;}catch(IllegalArgumentException e){return false;}}
    @Override int inspectorFooter(){return fullSize||confirm?0:38;}
    @Override void afterBuild(){
        layoutStages();
        if(inspectorFooter()==0)return;
        int x=footX,w=footW,y=footY+16;
        widget(new DmUi.Button(x,y,(w-4)/2,18,"Apply",DmUi.Kind.PRIMARY,()->{SpotifyHud.apply(h.look);refresh();}));
        widget(new DmUi.Button(x+(w-4)/2+4,y,w-(w-4)/2-4,18,"Revert",DmUi.Kind.SECONDARY,()->{h.look=SpotifyHud.saved();colorsText=h.look.colors();refresh();}));
    }
    @Override void drawOverlay(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(inspectorFooter()==0)return;
        DmUi.text(g,DmUi.fit(dirty()?"● Unsaved draft changes":"✓ Matches your saved HUD",footW),footX,footY+4,dirty()?DmUi.WARN:DmUi.OK);
    }
    private boolean validColors(String s){
        try{int[] c=SpotifyHud.parse(s);return h.look.mode()!=SpotifyLook.Mode.Flow||c.length==2;}catch(IllegalArgumentException e){return false;}
    }

    // ---- drawing --------------------------------------------------------------------------------
    @Override void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!compare||previewH()<=0)return;
        var content=SpotifyHud.content(h.look,true);
        var saved=SpotifyHud.saved();
        before.full(g,gr->SpotifyHud.draw(gr,saved,SpotifyHud.content(saved,true)));
        stage.full(g,gr->SpotifyHud.draw(gr,h.look,content));
        stage.box(g,SpotifyHud.bounds(h.look,content,width,height),DmUi.PINK);
        DmStage.tag(g,"Before · saved",before.x+4,before.y+4);DmStage.tag(g,"After · draft",stage.x+4,stage.y+4);
        int dx=dividerX(),top=Math.min(before.y,stage.y),bottom=Math.max(before.y+before.h,stage.y+stage.h),cy=(top+bottom)/2;
        g.fill(dx,top,dx+1,bottom,splitDrag||Math.abs(mx-dx)<=6&&my>=top&&my<=bottom?DmUi.PINK:0x66FFFFFF);
        DmUi.round(g,dx-8,cy-7,17,14,0xFFFFFFFF);DmUi.text(g,"‹›",dx-5,cy-3,0xFF16171C);
    }
    @Override boolean chromeless(){return confirm||super.chromeless();}
    @Override void drawChromeless(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!confirm){super.drawChromeless(g,mx,my,delta);return;}
        int cx=width/2,cy=height/2;
        g.fill(0,0,width,height,DmUi.SCRIM);
        DmUi.window(g,cx-124,cy-30,248,68);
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
        if(compare&&!fullSize&&e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&Math.abs(e.x()-dividerX())<=6){int[] a=previewArea();if(e.y()>=a[1]&&e.y()<=a[1]+a[3]){splitDrag=true;return true;}}
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(splitDrag){int[] a=previewArea();split=Math.max(.25,Math.min(.75,(e.x()-a[0])/(double)Math.max(1,a[2])));layoutStages();return true;}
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
            try{SpotifyHud.drawAt(g,look,c,0,0,width,false);}catch(RuntimeException ignored){}
            pose.popMatrix();g.disableScissor();
            if(on){DmUi.round(g,x+w-11,y+3,8,8,DmUi.PINK);DmUi.text(g,"✓",x+w-10,y+3,0xFF1A0612);}
        }
    }
}
