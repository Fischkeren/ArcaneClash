package com.arcaneclash.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes container-screen fields for themed inventory backgrounds. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("menu")
    AbstractContainerMenu arcaneClash$getMenu();

    @Accessor("leftPos")
    int arcaneClash$getLeftPos();

    @Accessor("topPos")
    int arcaneClash$getTopPos();

    @Accessor("imageWidth")
    int arcaneClash$getImageWidth();

    @Accessor("imageHeight")
    int arcaneClash$getImageHeight();
}
