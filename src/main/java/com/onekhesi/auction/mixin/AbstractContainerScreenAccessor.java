package com.onekhesi.auction.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access to the container position and hovered slot. Nothing is modified. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int onekhesi$leftPos();

    @Accessor("topPos")
    int onekhesi$topPos();

    @Accessor("hoveredSlot")
    Slot onekhesi$hoveredSlot();
}
