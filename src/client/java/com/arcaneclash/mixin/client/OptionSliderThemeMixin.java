package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reskins option sliders with the E-key menu track and handle. */
@Mixin(AbstractSliderButton.class)
public abstract class OptionSliderThemeMixin {
    @Shadow
    protected double value;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$renderOptionSlider(GuiGraphics graphics,
                                                int mouseX, int mouseY,
                                                float partialTick, CallbackInfo ci) {
        if (ClientUiStyle.useVanillaScreens()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (!(client.screen instanceof OptionsScreen)
                && !(client.screen instanceof OptionsSubScreen)) {
            return;
        }
        AbstractSliderButton slider = (AbstractSliderButton) (Object) this;
        MenuTheme.drawOptionSlider(graphics, client.font, slider.getMessage(),
                slider.getX(), slider.getY(), slider.getWidth(), slider.getHeight(),
                value, slider.active, slider.isHoveredOrFocused());
        ci.cancel();
    }
}
