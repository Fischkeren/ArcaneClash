package com.arcaneclash.mixin.client;

import com.arcaneclash.client.CombatHud;
import com.arcaneclash.client.ThemedHotbar;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the vanilla health, armour, hunger and experience widgets while the
 * Arcane Clash HUD is active. Outside a match the vanilla HUD is untouched.
 */
@Mixin(Gui.class)
public abstract class GuiHudMixin {
    @Inject(method = "renderPlayerHealth", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$hideHealth(GuiGraphics graphics, CallbackInfo ci) {
        if (CombatHud.replacesVanillaHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
    private static void arcaneClash$hideArmor(GuiGraphics graphics, Player player,
                                              int i, int j, int k, int l, CallbackInfo ci) {
        if (CombatHud.replacesVanillaHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$hideFood(GuiGraphics graphics, Player player,
                                      int i, int j, CallbackInfo ci) {
        if (CombatHud.replacesVanillaHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$hideExperienceBar(GuiGraphics graphics, int i, CallbackInfo ci) {
        if (CombatHud.replacesVanillaHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$hideExperienceLevel(GuiGraphics graphics,
                                                 DeltaTracker deltaTracker, CallbackInfo ci) {
        if (CombatHud.replacesVanillaHud()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$replaceHotbar(GuiGraphics graphics,
                                           DeltaTracker deltaTracker, CallbackInfo ci) {
        if (ThemedHotbar.shouldReplace()) {
            ci.cancel();
        }
    }
}
