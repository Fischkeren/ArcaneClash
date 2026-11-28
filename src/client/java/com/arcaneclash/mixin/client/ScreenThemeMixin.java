package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the plain/blurred background of the vanilla options screens with
 * the E-key menu backdrop. The ESC (pause) screen is intentionally untouched.
 */
@Mixin(Screen.class)
public abstract class ScreenThemeMixin {
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At("HEAD"), cancellable = true)
    private void arcaneClash$themeOptionsBackground(GuiGraphics graphics,
                                                    int mouseX, int mouseY,
                                                    float partialTick, CallbackInfo ci) {
        Object self = this;
        if ((self instanceof OptionsScreen || self instanceof OptionsSubScreen)
                && !ClientUiStyle.useVanillaScreens()) {
            Screen screen = (Screen) self;
            MenuTheme.drawBackdrop(graphics, screen.width, screen.height, 1.0F);
            ci.cancel();
        }
    }
}
