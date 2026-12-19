package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import java.nio.file.*;
import java.util.Locale;

/** Read-only inventory grid using Minecraft's item renderer. No ticks, packets or world scans. */
final class InventoryHud {
    static final class Settings {
        boolean enabled=false,hotbar=false,vertical=false,compact=false,details=true;
        double x=.025,y=.42,scale=1,opacity=.38;
        boolean imageEnabled=false,imageCover=false;
        String image="";
        double imageOpacity=.3;
        void sanitize(){x=finite(x,.025,0,1);y=finite(y,.42,0,1);scale=finite(scale,1,.5,3);opacity=finite(opacity,.38,0,1);imageOpacity=finite(imageOpacity,.3,0,1);if(image==null||image.length()>255)image="";}
    }
    private static Settings settings=new Settings();
    private static final Gson JSON=new Gson();
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-inventory-hud.json");
    private static final int CYAN=0xFF69DCEC,GREEN=0xFF91E9B0,WHITE=0xFFEAF3F6,MUTED=0xFFB2BFCF;
    private static final Identifier PANEL=Identifier.fromNamespaceAndPath("spotify_dm","inventory_panel");
    private static final Identifier FRAME=Identifier.fromNamespaceAndPath("spotify_dm","inventory_panel_frame");
    private static final Identifier SLOT=Identifier.fromNamespaceAndPath("spotify_dm","inventory_slot");
    private static InventoryGrid grid=new InventoryGrid(false,false,false);
    private static double finite(double v,double fallback,double min,double max){return Double.isFinite(v)?Math.clamp(v,min,max):fallback;}
    private static void refreshGrid(){grid=new InventoryGrid(settings.hotbar,settings.vertical,settings.compact);prepareImage(false);}
    private static void prepareImage(boolean force){InventoryImageLayer.prepare(settings.imageEnabled?settings.image:"",grid.width(),grid.height(),settings.imageCover,force);}
    private static void save(){
        settings.sanitize();refreshGrid();
        try{Files.createDirectories(FILE.getParent());var tmp=FILE.resolveSibling("dm-inventory-hud.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}
        catch(Exception e){DmChat.send("Could not save inventory HUD settings.");}
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}
    private static ItemStack[] previewItems;
    /** Live inventory (or a few sample items when empty) at its saved position, for the DM menu preview. */
    static void preview(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();boolean empty=mc.player==null||mc.player.getInventory().isEmpty();
        if(empty&&previewItems==null){previewItems=new ItemStack[36];java.util.Arrays.fill(previewItems,ItemStack.EMPTY);
            previewItems[9]=new ItemStack(Items.DIAMOND_PICKAXE);previewItems[10]=new ItemStack(Items.OBSIDIAN,64);previewItems[18]=new ItemStack(Items.ENDER_PEARL,16);previewItems[0]=new ItemStack(Items.DIAMOND_SWORD);}
        draw(g,empty?previewItems:null);
    }
    static void open(){DmStudio.show(InventoryHud::optionsPage);}
    static void openEditor(){HudStudio.open(model(),DmHome.Category.GENERAL);}
    static void openImage(){DmStudio.show(InventoryHud::imagePage);}
    static void imageFolder(){try{InventoryImageLayer.ensureFolder();org.lwjgl.sdl.SDLMisc.SDL_OpenURL(InventoryImageLayer.FOLDER.toUri().toString());}catch(Exception e){DmChat.send("Could not open the inventory image folder.");}}
    static void initialize(){
        try{if(Files.exists(FILE)){var loaded=JSON.fromJson(Files.readString(FILE),Settings.class);if(loaded!=null)settings=loaded;}}catch(Exception ignored){}
        settings.sanitize();refreshGrid();
        InventoryImageLayer.initialize(()->prepareImage(false));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","inventory"),(g,d)->{
            var mc=Minecraft.getInstance();
            if(!settings.enabled||mc.player==null||mc.level==null||mc.player.isSpectator()||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
            draw(g,null);
        });
    }
    private static void draw(GuiGraphicsExtractor g,ItemStack[] samples){
        var mc=Minecraft.getInstance();var pose=g.pose();double scale=grid.scale(settings.scale,g.guiWidth(),g.guiHeight());
        pose.pushMatrix();
        try{
            pose.translate(grid.left(settings.x,g.guiWidth(),scale),grid.top(settings.y,g.guiHeight(),scale));pose.scale((float)scale,(float)scale);
            int alpha=(int)Math.round(settings.opacity*255);
            if(alpha>0)g.blitSprite(RenderPipelines.GUI_TEXTURED,PANEL,0,0,grid.width(),grid.height(),alpha<<24|0xFFFFFF);
            if(settings.imageEnabled)InventoryImageLayer.draw(g,grid.width(),grid.height(),settings.imageOpacity);
            for(int i=0;i<grid.count();i++){
                int x=grid.x(i),y=grid.y(i);
                int inset=grid.compact()?0:-1,slotSize=grid.compact()?16:18;
                g.blitSprite(RenderPipelines.GUI_TEXTURED,SLOT,x+inset,y+inset,slotSize,slotSize,0x70B4CBDD);
                var stack=samples!=null?samples[grid.slot(i)]:mc.player.getInventory().getItem(grid.slot(i));
                if(stack.isEmpty())continue;
                g.item(stack,x,y);
                if(settings.details)g.itemDecorations(mc.font,stack,x,y);
            }
        }finally{pose.popMatrix();}
    }
    // ---- studio pages ----------------------------------------------------------------------------
    private static ItemStack[] editorSamples;
    private static ItemStack[] samples(){
        if(editorSamples==null){
            var a=new ItemStack[36];java.util.Arrays.fill(a,ItemStack.EMPTY);
            a[9]=new ItemStack(Items.DIAMOND_PICKAXE);a[10]=new ItemStack(Items.OBSIDIAN,64);a[11]=new ItemStack(Items.FISHING_ROD);a[12]=new ItemStack(Items.COD,32);
            a[18]=new ItemStack(Items.ENDER_PEARL,16);a[19]=new ItemStack(Items.TORCH,64);a[26]=new ItemStack(Items.DIAMOND,12);
            a[0]=new ItemStack(Items.DIAMOND_SWORD);a[1]=new ItemStack(Items.BOW);a[8]=new ItemStack(Items.GOLDEN_APPLE,8);
            editorSamples=a;
        }
        return editorSamples;
    }
    private static boolean inventoryEmpty(){
        var mc=Minecraft.getInstance();if(mc.player==null)return true;
        for(int i=0;i<36;i++)if(!mc.player.getInventory().getItem(i).isEmpty())return false;
        return true;
    }
    static HudStudio.Model model(){
        return new HudStudio.Model(){
            public String title(){return "Inventory HUD";}
            public String subtitle(){return inventoryEmpty()?"Sample items · your inventory is empty":"Your live inventory · drag on the preview · scroll to resize";}
            public int[] bounds(int w,int h){double k=grid.scale(settings.scale,w,h);return new int[]{grid.left(settings.x,w,k),grid.top(settings.y,h,k),(int)Math.ceil(grid.width()*k),(int)Math.ceil(grid.height()*k)};}
            public void moveTo(double l,double t,int w,int h){double k=grid.scale(settings.scale,w,h);settings.x=Math.clamp(l,0,Math.max(0,w-grid.width()*k))/Math.max(1,w);settings.y=Math.clamp(t,0,Math.max(0,h-grid.height()*k))/Math.max(1,h);}
            public double scale(){return settings.scale;}
            public void scale(double v){settings.scale=finite(v,settings.scale,.5,3);}
            public boolean canCenterX(){return false;}
            public boolean centerX(){return false;}
            public void centerX(boolean on,int w,int h){}
            public void reset(){settings.x=.025;settings.y=.42;settings.scale=1;}
            public void draw(GuiGraphicsExtractor g){InventoryHud.draw(g,inventoryEmpty()?samples():null);}
            public void save(){InventoryHud.save();}
            public java.util.function.BooleanSupplier enabled(){return ()->settings.enabled;}
            public Runnable toggle(){return InventoryHud::toggle;}
            public void controls(DmStudio.Form f,HudStudio page){
                f.button("Centre horizontally",DmUi.Kind.SECONDARY,()->{var mc=Minecraft.getInstance();int w=page.width,h=page.height;double k=grid.scale(settings.scale,w,h);settings.x=Math.max(0,(w-grid.width()*k)/2)/w;save();});
                f.header("Inventory");
                f.link("Layout and items","Hotbar, spacing, details, background",null,()->page.open(InventoryHud::optionsPage));
                f.link("Image overlay","Picture behind the grid",null,()->page.open(InventoryHud::imagePage));
            }
            public String note(){return "Oversized grids scale down to fit the screen.";}
        };
    }
    private static FormPage optionsPage(){
        return new FormPage("Inventory HUD","Live, read-only inventory grid; hidden while menus are open.",DmHome.Category.GENERAL,(p,w,i)->{
            w.button("Move & resize",DmUi.Kind.PRIMARY,()->p.open(()->HudStudio.placement(model(),p.section)));
            w.header("Layout");
            w.choice("Orientation",java.util.List.of(false,true),()->settings.vertical,v->{settings.vertical=v;save();},v->v?"Vertical (3 columns)":"Horizontal (9 columns)");
            w.choice("Spacing",java.util.List.of(false,true),()->settings.compact,v->{settings.compact=v;save();},v->v?"Compact":"Normal");
            w.toggle("Hotbar","Adds the hotbar as its own row.",()->settings.hotbar,()->{settings.hotbar=!settings.hotbar;save();});
            w.toggle("Item details","Stack counts, durability bars and cooldowns.",()->settings.details,()->{settings.details=!settings.details;save();});
            w.header("Panel");
            w.slider("Background opacity",0,1,.01,()->settings.opacity,v->{settings.opacity=v;save();},v->v<=0?"Clear":Math.round(v*100)+"%");
            w.link("Image overlay","Choose an image, fit and transparency",null,()->p.open(InventoryHud::imagePage));
            i.header("Image");i.note(settings.imageEnabled&&!settings.image.isEmpty()?settings.image:"No image selected.");
        }).feature(()->settings.enabled,InventoryHud::toggle);
    }
    private static FormPage imagePage(){
        return new FormPage("Image overlay","PNG / JPG / JPEG behind the items and grid lines.",DmHome.Category.GENERAL,(p,w,i)->{
            var files=InventoryImageLayer.files();
            w.button("Move & resize",DmUi.Kind.PRIMARY,()->p.open(()->HudStudio.placement(model(),p.section)));
            w.header("Image");
            w.custom(16,(g,x,y,width,mx,my)->DmUi.text(g,DmUi.fit(settings.image.isEmpty()?"No image selected":settings.image,width),x,y+3,DmUi.TEXT));
            if(!files.isEmpty())w.buttons("Previous",DmUi.Kind.SECONDARY,()->{choose(files,-1);p.refresh();},"Next",DmUi.Kind.SECONDARY,()->{choose(files,1);p.refresh();});
            w.choice("Fit",java.util.List.of(false,true),()->settings.imageCover,v->{settings.imageCover=v;save();},v->v?"Crop to fill":"Whole image");
            w.slider("Image opacity",0,1,.01,()->settings.imageOpacity,v->{settings.imageOpacity=v;save();},v->Math.round(v*100)+"%");
            w.header("Files");
            w.buttons("Open folder",DmUi.Kind.SECONDARY,InventoryHud::imageFolder,"Reload files",DmUi.Kind.SECONDARY,()->{prepareImage(true);p.refresh();});
            w.button("Clear image",DmUi.Kind.GHOST,()->{settings.image="";save();p.refresh();});
            i.header("Status");
            i.custom(24,(g,x,y,width,mx,my)->g.textWithWordWrap(DmUi.font(),Component.literal(!settings.imageEnabled?"Image overlay is off.":files.isEmpty()?"Put images in the folder, then Reload files.":InventoryImageLayer.status()),x,y+2,width,DmUi.MUTED,false));
        }).feature(()->settings.imageEnabled,()->{settings.imageEnabled=!settings.imageEnabled;save();});
    }
    private static void choose(java.util.List<String> files,int direction){
        if(files.isEmpty())return;int index=files.indexOf(settings.image);index=index<0?(direction>0?0:files.size()-1):Math.floorMod(index+direction,files.size());
        settings.image=files.get(index);settings.imageEnabled=true;save();
    }
}
