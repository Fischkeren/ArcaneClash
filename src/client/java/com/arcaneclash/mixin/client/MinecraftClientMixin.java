package com.arcaneclash.mixin.client;

import com.arcaneclash.client.CombatHud;
import com.arcaneclash.client.GameMenuScreen;
import com.arcaneclash.client.SpellLearningScreen;
import com.arcaneclash.net.CombatSyncPayload;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Replaces the vanilla inventory screen with the Arcane Clash game menu when
 * the inventory key (E) is pressed in survival or adventure mode.
 * Creative and spectator keep the vanilla behaviour.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
    @WrapOperation(
            method = "handleKeybinds",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V",
                    ordinal = 1
            )
    )
    private void arcaneClash$openGameMenu(Minecraft instance, Screen screen,
                                          Operation<Void> original) {
        if (screen instanceof InventoryScreen
                && instance.player != null
                && !instance.player.isCreative()
                && !instance.player.isSpectator()) {
            CombatSyncPayload state = CombatHud.current();
            if (state != null && state.active() && !state.classId().isEmpty()) {
                instance.setScreen(new SpellLearningScreen());
            } else {
                instance.setScreen(new GameMenuScreen());
            }
        } else {
            original.call(instance, screen);
        }
    }

}
