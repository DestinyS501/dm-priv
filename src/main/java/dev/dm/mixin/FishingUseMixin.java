package dev.dm.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Invoke the normal right-click handler so other mods retain their input protections. */
@Mixin(Minecraft.class)
public interface FishingUseMixin {
    @Accessor("rightClickDelay") int dm$rightClickDelay();
    @Invoker("startUseItem") void dm$useItem();
}
