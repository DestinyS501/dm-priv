package dev.dm.mixin;

import dev.dm.spotify.ChatGifs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class GifChatMixin {
    @Shadow protected EditBox input;
    @Shadow private ChatComponent.DisplayMode displayMode;
    @Unique private String dm$hoverUrl;
    @Unique private long dm$hoverSince;

    @Inject(method = "init", at = @At("TAIL"))
    private void dm$reserveButton(CallbackInfo info) {
        if (ChatGifs.enabled()) input.setWidth(Math.max(12, input.getWidth() - 32));
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void dm$openPicker(MouseButtonEvent event, boolean twice, CallbackInfoReturnable<Boolean> info) {
        if (!ChatGifs.enabled() || event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return;
        var window = Minecraft.getInstance().getWindow();
        if (dm$overButton(event.x(), event.y(), window.getGuiScaledWidth(), window.getGuiScaledHeight())) {
            ChatGifs.openFromChat((ChatScreen)(Object)this, input.getValue());
            info.setReturnValue(true);
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void dm$render(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo info) {
        if (!ChatGifs.enabled()) return;
        var mc = Minecraft.getInstance();
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        graphics.fill(width - 32, height - 14, width - 3, height - 2,
            dm$overButton(x, y, width, height) ? 0xFFD42D99 : 0xFF65304F);
        graphics.text(mc.font, "GIF", width - 25, height - 12, 0xFFFFFFFF, false);
        String hovered = null;
        if (y < height - 16 && displayMode != null) {
            var finder = new ActiveTextCollector.ClickableStyleFinder(mc.font, x, y);
            mc.gui.hud.getChat().captureClickableText(finder, height, mc.gui.hud.getGuiTicks(), displayMode);
            hovered = ChatGifs.hoverUrl(finder.result());
        }
        if (!java.util.Objects.equals(hovered, dm$hoverUrl)) {
            dm$hoverUrl = hovered;
            dm$hoverSince = System.nanoTime();
        }
        if (hovered != null && System.nanoTime() - dm$hoverSince >= 250_000_000)
            ChatGifs.drawHover(graphics, hovered, x, y, dm$hoverSince);
    }

    @Unique private static boolean dm$overButton(double x, double y, int width, int height) {
        return x >= width - 32 && x < width - 3 && y >= height - 14 && y < height - 2;
    }
}
