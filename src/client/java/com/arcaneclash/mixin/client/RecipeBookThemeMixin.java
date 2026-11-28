package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Replaces the light recipe-book panel texture with the E-key menu panel. */
@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookThemeMixin {
    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"
            )
    )
    private void arcaneClash$themeRecipeBook(GuiGraphics graphics, ResourceLocation texture,
                                             int x, int y, int u, int v,
                                             int width, int height,
                                             Operation<Void> original) {
        if (ClientUiStyle.useVanillaScreens()) {
            original.call(graphics, texture, x, y, u, v, width, height);
            return;
        }
        MenuTheme.drawPanel(graphics, x, y, width, height, true);
    }
}
