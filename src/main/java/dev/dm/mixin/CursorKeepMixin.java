package dev.dm.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dm.spotify.CursorKeep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Restores the cursor position when a menu opens right after another closed (see CursorKeep). */
@Mixin(MouseHandler.class)
public abstract class CursorKeepMixin {
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Shadow @Final private Minecraft minecraft;

    /** Runs as the mouse is captured, before vanilla moves the cursor to the centre. */
    @Inject(method="grabMouse",at=@At(value="FIELD",target="Lnet/minecraft/client/MouseHandler;mouseGrabbed:Z",opcode=Opcodes.PUTFIELD))
    private void dm$rememberCursor(CallbackInfo ci){CursorKeep.grabbing(xpos,ypos);}

    /** After vanilla releases the mouse at the centre, move it back if a menu just replaced another. */
    @Inject(method="releaseMouse",at=@At("TAIL"))
    private void dm$keepCursor(CallbackInfo ci){
        double[] p=CursorKeep.released(minecraft.gui.screen());
        if(p==null)return;
        xpos=p[0];ypos=p[1];
        InputConstants.releaseMouse(minecraft.getWindow(),p[0],p[1]);
    }
}
