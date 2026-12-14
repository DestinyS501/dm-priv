package dev.dm.spotify;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.font.GlyphInfo;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.RandomSource;
import java.nio.file.*;
import java.util.function.Supplier;

/** Keep the selected font. Refine only synthetic TrueType bold while rendering alert titles. */
public final class TitleFonts {
    private static final class Depth { int value; }
    private static final ThreadLocal<Depth> DEPTH=ThreadLocal.withInitial(Depth::new);
    private static final class Settings { boolean enabled=true; }
    private static Settings settings=new Settings();
    private static Font font;
    private static GlyphSource lastSource,lastRefined;
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-title-font.json");}
    static void initialize(){try{if(Files.exists(file())){var s=new Gson().fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;try{var tmp=file().resolveSibling("dm-title-font.json.tmp");Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save title lettering settings.");}}
    public static <T> T scoped(Supplier<T> operation){var state=DEPTH.get();state.value++;try{return operation.get();}finally{state.value--;}}
    public static void scoped(Runnable operation){scoped(()->{operation.run();return null;});}
    static boolean scoped(){return DEPTH.get().value>0;}
    static boolean appliesTo(FontDescription requested){return enabled()&&FontDescription.DEFAULT.equals(requested)&&scoped();}
    public static GlyphSource refine(GlyphSource source,FontDescription requested){return appliesTo(requested)?wrapped(source):source;}
    private static GlyphSource wrapped(GlyphSource source){
        if(source instanceof RefinedSource)return source;
        if(source!=lastSource){lastSource=source;lastRefined=new RefinedSource(source);}
        return lastRefined;
    }
    static Font font(){
        if(!enabled())return Minecraft.getInstance().font;
        if(font==null)font=new Font(new Font.Provider(){
            private Font.Provider provider(){return ((FontProviderAccess)Minecraft.getInstance().font).dm$titleProvider();}
            public GlyphSource glyphs(FontDescription description){var source=provider().glyphs(description);return FontDescription.DEFAULT.equals(description)?wrapped(source):source;}
            public EffectGlyph effect(){return provider().effect();}
        });
        return font;
    }
    /** Reuse the exact selected typeface and regular advances; just reduce the synthetic second stroke. */
    static GlyphInfo refinedInfo(GlyphInfo original){return new GlyphInfo(){
        public float getAdvance(){return original.getAdvance();}
        public float getAdvance(boolean bold){return original.getAdvance()+(bold?getBoldOffset()+.15f:0);}
        public float getBoldOffset(){return Math.min(.25f,original.getBoldOffset());}
        public float getShadowOffset(){return original.getShadowOffset();}
    };}
    private static BakedGlyph wrap(BakedGlyph original){
        var info=refinedInfo(original.info());
        return new BakedGlyph(){
            public GlyphInfo info(){return info;}
            public TextRenderable.Styled createGlyph(float x,float y,int color,int shadow,Style style,float boldOffset,float shadowOffset){return original.createGlyph(x,y,color,shadow,style,boldOffset,shadowOffset);}
        };
    }
    private static final class RefinedSource implements GlyphSource {
        private final GlyphSource source;
        private final boolean bdcraft;
        private final Int2ObjectOpenHashMap<BakedGlyph> glyphs=new Int2ObjectOpenHashMap<>();
        RefinedSource(GlyphSource source){this.source=source;this.bdcraft=bdcraftLoaded();}
        private boolean refineCodepoint(int cp){return bdcraft&&cp>32&&cp<=0x024F;}
        public BakedGlyph getGlyph(int codepoint){return glyphs.computeIfAbsent(codepoint,cp->{var glyph=source.getGlyph(cp);return refineCodepoint(cp)?wrap(glyph):glyph;});}
        public BakedGlyph getRandomGlyph(RandomSource random,int codepoint){var glyph=source.getRandomGlyph(random,codepoint);return refineCodepoint(codepoint)?wrap(glyph):glyph;}
    }
    /** Once per glyph-source/resource reload, never a per-frame file lookup. */
    private static boolean bdcraftLoaded(){
        try{
            for(var resource:Minecraft.getInstance().getResourceManager().getResourceStack(Identifier.fromNamespaceAndPath("minecraft","font/default.json"))){
                try(var reader=resource.openAsReader()){
                    var json=JsonParser.parseReader(reader).getAsJsonObject();
                    if(!json.has("providers"))continue;
                    for(var value:json.getAsJsonArray("providers")){
                        var provider=value.getAsJsonObject();
                        if(provider.has("type")&&provider.get("type").getAsString().equals("ttf")&&provider.has("file")&&provider.get("file").getAsString().endsWith("comickbookbdcraft.ttf"))return true;
                    }
                }
            }
        }catch(Exception ignored){}
        return false;
    }
}
