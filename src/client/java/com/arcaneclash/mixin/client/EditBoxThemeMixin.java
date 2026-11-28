package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ArcaneInventoryScreen;
import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Themes text fields (creative search, recipe book search) with the panel look. */
@Mixin(EditBox.class)
public abstract class EditBoxThemeMixin {
    @WrapOperation(
            method = "renderWidget",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"
            )
    )
    private void arcaneClash$themeEditBox(GuiGraphics graphics, ResourceLocation sprite,
                                          int x, int y, int width, int height,
                                          Operation<Void> original) {
        if (ClientUiStyle.useVanillaScreens()) {
            original.call(graphics, sprite, x, y, width, height);
            return;
        }
        if (Minecraft.getInstance().screen instanceof CreativeModeInventoryScreen
                || Minecraft.getInstance().screen instanceof ArcaneInventoryScreen
                || Minecraft.getInstance().screen instanceof OptionsScreen
                || Minecraft.getInstance().screen instanceof OptionsSubScreen) {
            MenuTheme.drawPanel(graphics, x, y, width, height, true);
            return;
        }
        original.call(graphics, sprite, x, y, width, height);
    }
}
