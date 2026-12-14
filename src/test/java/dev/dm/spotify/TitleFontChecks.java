package dev.dm.spotify;

import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import java.util.concurrent.atomic.AtomicBoolean;

final class TitleFontChecks {
    private static int checks;
    private static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
    static int run(){
        var normal=FontDescription.DEFAULT;var custom=new FontDescription.Resource(Identifier.fromNamespaceAndPath("example","icons"));
        check(!TitleFonts.scoped(),"no ambient title context");check(!TitleFonts.appliesTo(normal),"chat/menu glyphs unchanged");
        TitleFonts.scoped(()->{
            check(TitleFonts.appliesTo(normal),"title glyph metrics refined");check(!TitleFonts.appliesTo(custom),"explicit icon/custom fonts retained");
            check(Style.EMPTY.getFont().equals(normal),"selected font is never replaced");
            TitleFonts.scoped(()->check(TitleFonts.scoped(),"nested title context active"));check(TitleFonts.scoped(),"nested exit retains outer context");
            var other=new AtomicBoolean(true);var thread=new Thread(()->other.set(TitleFonts.scoped()));thread.start();
            try{thread.join(3000);}catch(InterruptedException e){throw new AssertionError(e);}
            check(!other.get(),"title routing cannot leak to another thread");
        });check(!TitleFonts.scoped(),"normal return releases context");
        try{TitleFonts.scoped(()->{throw new IllegalArgumentException("test only");});}catch(IllegalArgumentException expected){}
        check(!TitleFonts.scoped()&&!TitleFonts.appliesTo(normal),"throwing renderer restores ordinary font behavior");
        var original=GlyphInfo.simple(5);var refined=TitleFonts.refinedInfo(original);
        check(refined.getAdvance()==original.getAdvance()&&refined.getAdvance(false)==original.getAdvance(false),"regular BDcraft spacing remains exact");
        check(refined.getBoldOffset()==.25f,"TTF bold gets a subtle quarter-pixel stroke");
        check(Math.abs(refined.getAdvance(true)-5.4f)<.001,"bold measurement includes stroke and a small letter gap");
        check(refined.getShadowOffset()==original.getShadowOffset(),"shadow settings retained");
        check(original.getBoldOffset()==1&&original.getAdvance(true)==6,"original chat/menu metrics never mutated");
        return checks;
    }
}
