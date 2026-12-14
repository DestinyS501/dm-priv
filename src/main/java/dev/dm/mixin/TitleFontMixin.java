package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dm.spotify.FontProviderAccess;
import dev.dm.spotify.TitleFonts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Font.class)
public abstract class TitleFontMixin implements FontProviderAccess {
    @Accessor("provider") public abstract Font.Provider dm$titleProvider();
    @ModifyReturnValue(method="getGlyphSource",at=@At("RETURN"))
    private GlyphSource dm$titleFont(GlyphSource original,FontDescription description){return TitleFonts.refine(original,description);}
}
