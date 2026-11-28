package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import com.arcaneclash.client.ThemedHotbar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the vanilla PauseScreen layout/button positions but gives it the
 * E-key menu backdrop and draws the themed hotbar on top.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenThemeMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$themePauseBackground(GuiGraphics graphics,
                                                  int mouseX, int mouseY,
                                                  float partialTick, CallbackInfo ci) {
        if (ClientUiStyle.useVanillaScreens()) {
            return;
        }
        Screen screen = (Screen) (Object) this;
        MenuTheme.drawBackdrop(graphics, screen.width, screen.height, 1.0F);
        // Drawn before the pause buttons: at small GUI sizes the bottom row
        // stays above the hotbar instead of being covered by it.
        ThemedHotbar.renderOverlay(graphics);
        ci.cancel();
    }
}
