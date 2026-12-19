package dev.dm.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access to the hovered slot and inventory position, for DM's item value side panel. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("hoveredSlot") Slot dm$hoveredSlot();
    @Accessor("leftPos") int dm$leftPos();
    @Accessor("topPos") int dm$topPos();
    @Accessor("imageWidth") int dm$imageWidth();
}
