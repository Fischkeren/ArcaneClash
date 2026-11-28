package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reskins buttons and cycle buttons on vanilla options screens. */
@Mixin(AbstractButton.class)
public abstract class OptionButtonThemeMixin {
    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$renderOptionButton(GuiGraphics graphics,
                                                int mouseX, int mouseY,
                                                float partialTick, CallbackInfo ci) {
        if (ClientUiStyle.useVanillaScreens()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (!(client.screen instanceof OptionsScreen)
                && !(client.screen instanceof OptionsSubScreen)
                && !(client.screen instanceof PauseScreen)) {
            return;
        }
        AbstractButton button = (AbstractButton) (Object) this;
        MenuTheme.drawOptionButton(graphics, client.font, button.getMessage(),
                button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                button.active, button.isHoveredOrFocused());
        ci.cancel();
    }
}
