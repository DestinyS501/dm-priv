package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import dev.dm.mixin.ContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;
import java.nio.file.*;

/**
 * Scrollable tooltips: while an item tooltip is on screen the mouse wheel moves it up and down
 * (with or without Shift) and Ctrl + wheel zooms it. Everything resets when a different
 * tooltip appears. Independent DM implementation of the idea behind NoammAddons' "Scrollable
 * Tooltips" (Noamm9/NoammAddons, CC0-1.0).
 */
public final class TooltipScroll {
    static final class Settings {
        boolean enabled=true;
        int scale=100,scrollSpeed=3,scaleSpeed=3;
        void sanitize(){scale=Math.clamp(scale,50,200);scrollSpeed=Math.clamp(scrollSpeed,1,10);scaleSpeed=Math.clamp(scaleSpeed,1,10);}
    }
    static final float MIN_SCALE=0.3f,MAX_SCALE=3f;
    private static final boolean NOAMM=FabricLoader.getInstance().isModLoaded("noammaddons"),ATHEN=FabricLoader.getInstance().isModLoaded("athen");
    private static String other;
    private static boolean checkedOnce;
    private static long otherChecked,noammStamp=-2,athenStamp=-2;
    private static boolean noammOn,athenOn,athenCustom,athenSeparated;
    private static Settings settings=new Settings();
    private static final TooltipScrollState state=new TooltipScrollState();
    private static Object lastScreen,lastSlot;
    private static ItemStack lastItem=ItemStack.EMPTY;
    private static final ThreadLocal<Frame> frames=new ThreadLocal<>();
    private static final int ANCHOR=32;
    private TooltipScroll(){}

    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-tooltip-scroll.json");}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=new Gson().fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}
        catch(Exception e){org.slf4j.LoggerFactory.getLogger("DM").warn("Could not read tooltip scroll settings; using defaults.",e);}
        settings.sanitize();
        // Register before the container handles its wheel, never for DM/config screens.
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->{
            reset();
            if(screen instanceof AbstractContainerScreen<?>)ScreenMouseEvents.allowMouseScroll(screen).register((s,mx,my,h2,v)->{
                var c=Minecraft.getInstance();
                if(!active()||!sameHover(s,mx,my)){reset();return true;}
                return !state.wheel(h2,v,c.hasControlDown(),settings.scrollSpeed,settings.scaleSpeed,System.nanoTime());
            });
        });
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;reset();save();}
    private static boolean active(){return settings.enabled&&otherScroller()==null;}
    /**
     * Another mod's tooltip scrolling that is switched on (NoammAddons' Item Tooltip → Scrollable
     * Tooltips, Athen's Scrollable Tooltip or Custom Tooltip scrolling), or null. While one is on, DM
     * steps aside so tooltips don't move twice and that mod still gets the wheel. Configs are re-read
     * at most every 5 s, and only when the file changed.
     */
    static String otherScroller(){
        if(!NOAMM&&!ATHEN)return null;
        long now=System.nanoTime();
        if(checkedOnce&&now-otherChecked<5_000_000_000L)return other;
        checkedOnce=true;otherChecked=now;
        var dir=FabricLoader.getInstance().getConfigDir();
        if(NOAMM){var f=dir.resolve("NoammAddons/config.json");long st=stamp(f);if(st!=noammStamp){noammStamp=st;noammOn=st>=0&&noammFlag(read(f));}}
        if(ATHEN){var f=dir.resolve("athen/config/Config.json");long st=stamp(f);if(st!=athenStamp){athenStamp=st;String contents=st>=0?read(f):"";athenOn=athenFlag(contents);athenCustom=athenCustom(contents);athenSeparated=athenSeparated(contents);}}
        return other=noammOn?"NoammAddons' Scrollable Tooltips (General → Item Tooltip)":athenOn?"Athen's Scrollable Tooltip":null;
    }
    private static long stamp(Path f){try{return Files.exists(f)?Files.getLastModifiedTime(f).toMillis():-1;}catch(Exception e){return -1;}}
    private static String read(Path f){try{return Files.readString(f);}catch(Exception e){return "";}}
    /** Pure parse, for checks: Athen's Scrollable Tooltip module, or Custom Tooltip with its own scrolling, is on. */
    static boolean athenFlag(String json){
        try{
            var o=com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            // Current Athen wraps settings in a versioned data envelope. Older flat files still work.
            if(o.has("@athen:data"))o=o.getAsJsonObject("@athen:data").getAsJsonObject("data");
            // Its custom renderer takes precedence over the generic scroller, even if both are on.
            if(on(o,"customTooltip"))return on(o,"customTooltip.scroll$vertical")||on(o,"customTooltip.scroll$horizontal")||on(o,"customTooltip.scroll$scale");
            return on(o,"scrollableTooltip")&&(on(o,"scrollableTooltip.vertical")||on(o,"scrollableTooltip.horizontal")||on(o,"scrollableTooltip.scale"));
        }catch(RuntimeException e){return false;}
    }
    private static boolean on(com.google.gson.JsonObject o,String key){var v=o.get(key);return v!=null&&v.isJsonPrimitive()&&v.getAsJsonPrimitive().isBoolean()&&v.getAsBoolean();}
    /** Pure parse, for checks: Item Tooltip enabled and its Scrollable Tooltips setting on. */
    static boolean noammFlag(String json){
        try{
            var cfg=com.google.gson.JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("config");
            for(var el:cfg){
                var o=el.getAsJsonObject();
                if(!o.has("name")||!"Item Tooltip".equals(o.get("name").getAsString()))continue;
                var st=o.getAsJsonObject("configSettings");
                return o.has("enabled")&&o.get("enabled").getAsBoolean()&&st!=null&&st.has("Scrollable Tooltips")&&st.get("Scrollable Tooltips").getAsBoolean();
            }
        }catch(RuntimeException ignored){}
        return false;
    }

    @FunctionalInterface public interface Renderer {
        void draw(List<ClientTooltipComponent> lines,ClientTooltipPositioner positioner,boolean focused);
    }
    interface Surface {
        org.joml.Matrix3x2fStack pose();
        int width();int height();
        void clip(int left,int top,int right,int bottom);
        void unclip();void nextLayer();
    }
    record Decoration(int extraHeight,int headerGap) {}
    /** Athen's separated header/body add layout space beyond the measured component sum. */
    static boolean athenCustom(String json){try{return on(athenData(json),"customTooltip");}catch(RuntimeException e){return false;}}
    static boolean athenSeparated(String json){
        try{var o=athenData(json);return on(o,"customTooltip")&&o.has("customTooltip.tooltip$style")&&o.get("customTooltip.tooltip$style").getAsInt()==1;}
        catch(RuntimeException e){return false;}
    }
    private static com.google.gson.JsonObject athenData(String json){
        var o=com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        return o.has("@athen:data")?o.getAsJsonObject("@athen:data").getAsJsonObject("data"):o;
    }
    public static boolean render(GuiGraphicsExtractor g,Font font,List<ClientTooltipComponent> lines,ClientTooltipPositioner original,boolean focused,Renderer renderer){
        var screen=Minecraft.getInstance().gui.screen();
        if(lines.isEmpty()||!active()||!(screen instanceof AbstractContainerScreen<?>)||!(screen instanceof ContainerScreenAccessor access)){
            reset();return false;
        }
        var slot=access.dm$hoveredSlot();
        if(slot==null||!slot.hasItem()){reset();return false;}
        remember(screen,slot,slot.getItem());state.baseScale(settings.scale/100.0);
        int width=g.guiWidth(),height=g.guiHeight();
        Surface surface=new Surface(){
            public org.joml.Matrix3x2fStack pose(){return g.pose();}
            public int width(){return width;}public int height(){return height;}
            public void clip(int l,int t,int r,int b){g.enableScissor(l,t,r,b);}
            public void unclip(){g.disableScissor();}public void nextLayer(){g.nextStratum();}
        };
        var decoration=new Decoration(athenCustom&&athenSeparated?12:2,athenCustom?(athenSeparated?10:2):focused?2:0);
        renderScoped(state,surface,font,lines,original,focused,decoration,System.nanoTime(),renderer);
        return true;
    }
    /** Keeps the original renderer and text components; only the item-name row is replayed. */
    static void renderScoped(TooltipScrollState state,Surface surface,Font font,List<ClientTooltipComponent> lines,ClientTooltipPositioner original,boolean focused,Decoration decoration,long now,Renderer renderer){
        if(lines.isEmpty())return;
        var pose=surface.pose();pose.pushMatrix();
        try(var frame=frame()){
            frame.surface=surface;frame.initial=new org.joml.Matrix3x2f(pose);
            frame.headerHeight=lines.getFirst().getHeight(font);frame.headerGap=decoration.headerGap();
            state.contentBounds(frame.headerHeight+frame.headerGap,lines.getLast().getHeight(font));
            frame.extraHeight=lines.size()>1?decoration.extraHeight():2;frame.multiline=lines.size()>1;
            var positioned=positioned(state,pose,original,surface.width(),surface.height(),now);
            renderer.draw(lines,positioned,focused);
            frame.unclip();
            if(frame.sticky){
                frame.headerPass=true;surface.nextLayer();
                frame.clip(frame.placement.top()-4*frame.placement.scale(),frame.headerBottom());
                try{renderer.draw(List.of(new HeaderWidth(lines.getFirst(),frame.contentWidth)),positioned,false);}
                finally{frame.unclip();}
            }
        }finally{pose.popMatrix();}
    }
    private record HeaderWidth(ClientTooltipComponent original,int width) implements ClientTooltipComponent {
        public int getWidth(Font font){return width;}
        public int getHeight(Font font){return original.getHeight(font);}
        public boolean showTooltipWithItemInHand(){return original.showTooltipWithItemInHand();}
        public void extractText(GuiGraphicsExtractor g,Font font,int x,int y){original.extractText(g,font,x,y);}
        public void extractImage(Font font,int x,int y,int width,int height,GuiGraphicsExtractor g){original.extractImage(font,x,y,width,height,g);}
    }

    /** Dimensions/lore can change on Shift without changing the hovered item. */
    static TooltipScrollState remember(Object screen,Object slot,ItemStack item){
        if(lastScreen!=screen||lastSlot!=slot||!sameHoverItem(lastItem,item))state.reset();
        if(lastScreen!=screen||lastSlot!=slot||!ItemStack.isSameItemSameComponents(lastItem,item))lastItem=item.copy();
        lastScreen=screen;lastSlot=slot;
        return state;
    }

    /** Lore/countdown refreshes keep a reading session; a genuinely different item does not. */
    static boolean sameHoverItem(ItemStack a,ItemStack b){
        if(ItemStack.isSameItemSameComponents(a,b))return true;
        if(a.isEmpty()||b.isEmpty()||a.getItem()!=b.getItem())return false;
        var left=SkyItems.data(a);var right=SkyItems.data(b);
        if(left==null||right==null)return false;
        String id=SkyItems.baseId(left);if(id.isEmpty()||!id.equals(SkyItems.baseId(right)))return false;
        String uuid=left.getStringOr("uuid","");
        if(!uuid.isEmpty())return uuid.equals(right.getStringOr("uuid",""));
        // Without a unique UUID, keep meaningful custom data, name and enchant changes distinct.
        return right.getStringOr("uuid","").isEmpty()&&left.equals(right)
            &&java.util.Objects.equals(a.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME),b.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME))
            &&java.util.Objects.equals(a.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS),b.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS));
    }

    /** Positions text, images and backing together, including a custom renderer's own dimensions. */
    static ClientTooltipPositioner positioned(TooltipScrollState state,org.joml.Matrix3x2fStack pose,ClientTooltipPositioner original,int screenW,int screenH,long now){
        // Normally requested exactly once. Restore our previous transform if a custom renderer
        // asks again; do not stack the zoom/translation twice.
        var initial=new org.joml.Matrix3x2f(pose);
        return (sw,sh,mx,my,width,height)->{
            var frame=frames.get();
            TooltipScrollState.Placement placement;
            if(frame!=null&&frame.headerPass){placement=frame.placement;}
            else{
                int extra=frame==null?0:frame.extraHeight;
                double scale=state.scaleForWidth(width,screenW);
                var preferred=original.positionTooltip(screenW,screenH,mx,my,(int)Math.ceil(width*scale),(int)Math.ceil((height+extra)*scale));
                placement=state.place(width,height+extra,screenW,screenH,preferred.x(),preferred.y(),now);
                if(frame!=null){
                    frame.width=Math.max(screenW,width+3*ANCHOR);frame.height=Math.max(screenH,height+extra+3*ANCHOR);
                    frame.placement=placement;frame.contentWidth=width;
                    frame.sticky=frame.multiline&&(state.offset()>0||placement.top()>placement.y()+.001);
                    if(frame.sticky)frame.clip(frame.headerBottom(),screenH);
                }
            }
            double y=frame!=null&&frame.headerPass?placement.top():placement.y();
            pose.set(initial);
            pose.translate((float)(placement.x()-ANCHOR*placement.scale()),(float)(y-ANCHOR*placement.scale()));
            pose.scale((float)placement.scale(),(float)placement.scale());
            return new Vector2i(ANCHOR,ANCHOR);
        };
    }

    /** Scoped to this tooltip extraction, never the window, screen layout or mouse coordinates. */
    public static Frame frame(){var frame=new Frame(frames.get());frames.set(frame);return frame;}
    public static final class Frame implements AutoCloseable {
        private final Frame previous;
        private int width,height,headerHeight,headerGap,extraHeight,contentWidth;
        private boolean multiline,sticky,headerPass,clipped;
        private Surface surface;
        private org.joml.Matrix3x2f initial;
        private TooltipScrollState.Placement placement;
        private Frame(Frame previous){this.previous=previous;}
        private double headerBottom(){return placement.top()+(headerHeight+headerGap)*placement.scale();}
        private void clip(double top,double bottom){
            if(surface==null)return;
            unclip();var pose=surface.pose();pose.pushMatrix();
            try{pose.set(initial);surface.clip(0,(int)Math.ceil(top),surface.width(),(int)Math.ceil(bottom));clipped=true;}
            finally{pose.popMatrix();}
        }
        private void unclip(){if(clipped){surface.unclip();clipped=false;}}
        @Override public void close(){try{unclip();}finally{if(previous==null)frames.remove();else frames.set(previous);}}
    }
    public static int viewportWidth(int real){var frame=frames.get();return frame!=null&&frame.width>0?frame.width:real;}
    public static int viewportHeight(int real){var frame=frames.get();return frame!=null&&frame.height>0?frame.height:real;}

    private static boolean sameHover(Object screen,double mx,double my){
        if(lastScreen!=screen||!(screen instanceof ContainerScreenAccessor access))return false;
        var slot=access.dm$hoveredSlot();
        if(slot==null||slot!=lastSlot||!slot.hasItem()||!sameHoverItem(lastItem,slot.getItem()))return false;
        int x=access.dm$leftPos()+slot.x,y=access.dm$topPos()+slot.y;
        return mx>=x-1&&mx<x+17&&my>=y-1&&my<y+17;
    }
    static void reset(){state.reset();lastScreen=lastSlot=null;lastItem=ItemStack.EMPTY;}

    private static void save(){
        try{
            var tmp=file().resolveSibling("dm-tooltip-scroll.json.tmp");
            Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){DmChat.send("Could not save tooltip scroll settings.");}
    }
    static void open(){FormPage.open("Scrollable tooltips","Scroll and zoom item tooltips, even when they fit on screen.",DmHome.Category.TOOLS,TooltipScroll::enabled,TooltipScroll::toggle,(p,w,i)->{
        w.toggle("Enabled",null,TooltipScroll::enabled,TooltipScroll::toggle);
        var o=otherScroller();if(o!=null)w.note("Paused: "+o+" is on. Turn it off there and DM's takes over within a few seconds.");
        w.slider("Tooltip scale",50,200,5,()->settings.scale,v->{settings.scale=(int)Math.round(v);save();},v->Math.round(v)+"%");
        w.slider("Scroll speed",1,10,1,()->settings.scrollSpeed,v->{settings.scrollSpeed=(int)Math.round(v);save();},v->String.valueOf(Math.round(v)));
        w.slider("Scale speed",1,10,1,()->settings.scaleSpeed,v->{settings.scaleSpeed=(int)Math.round(v);save();},v->String.valueOf(Math.round(v)));
        w.note("In inventories and menus. Wheel scrolls item tooltips without Shift, including ones that fit on screen. The item name stays pinned while its details scroll below. At their edges the menu stays still. Ctrl + wheel (⌘ on Mac): zoom; wide tooltips fit the screen. Hovering another item resets it.");
        i.note("Idea from NoammAddons' Scrollable Tooltips (CC0-1.0); DM's own implementation.");
    });}
}
