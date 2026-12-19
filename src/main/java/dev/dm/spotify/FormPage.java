package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.function.BooleanSupplier;

/**
 * A feature page in the studio: settings and records fill the workspace, while the inspector
 * holds the feature summary and quick actions. Used for pages that gain nothing from a live
 * HUD preview (corpse labels, highlights, reminders, connection, targets…).
 */
class FormPage extends DmStudio {
    interface Builder { void build(FormPage page,Form work,Form inspector); }
    interface Painter { void paint(FormPage page,GuiGraphicsExtractor g,int mx,int my); }
    private final String subtitle;private final Builder builder;
    private BooleanSupplier state;private Runnable toggle;private Painter painter;private String inspectorTitle="Feature";
    FormPage(String title,String subtitle,DmHome.Category section,Builder builder){super(title,section);this.subtitle=subtitle;this.builder=builder;}
    static void open(String title,String subtitle,DmHome.Category section,Builder builder){show(()->new FormPage(title,subtitle,section,builder));}
    static void open(String title,String subtitle,DmHome.Category section,BooleanSupplier state,Runnable toggle,Builder builder){show(()->new FormPage(title,subtitle,section,builder).feature(state,toggle));}
    /** A command-only menu: no library tabs, and Back/Escape close it instead of opening the library. */
    FormPage standalone(){standalone=true;return this;}
    FormPage feature(BooleanSupplier state,Runnable toggle){this.state=state;this.toggle=toggle;return this;}
    FormPage painter(Painter painter){this.painter=painter;return this;}
    private java.util.function.Consumer<FormPage> ticker;private int ticks;
    /** Called twice a second while the page is open (records, timers). */
    FormPage ticker(java.util.function.Consumer<FormPage> ticker){this.ticker=ticker;return this;}
    @Override public void tick(){super.tick();if(ticker!=null&&++ticks%10==0)ticker.accept(this);}
    FormPage inspectorTitle(String title){this.inspectorTitle=title;return this;}
    @Override String subtitle(){return subtitle;}
    @Override BooleanSupplier enabledState(){return state;}
    @Override Runnable enabledToggle(){return toggle;}
    @Override String inspectorTitle(){return inspectorTitle;}
    @Override boolean compactDrawerDefaultOpen(){return false;}
    @Override void build(){builder.build(this,work,inspector);}
    @Override void drawWorkspace(GuiGraphicsExtractor g,int mx,int my,float delta){if(painter!=null)painter.paint(this,g,mx,my);}
    int workX(){return workX;}int workY(){return workY;}int workW(){return workW;}int workH(){return workH;}
}
