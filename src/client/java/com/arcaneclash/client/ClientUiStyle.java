package com.arcaneclash.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Decides whether vanilla screens and HUD should keep their original look.
 *
 * <p>In creative mode every vanilla page (creative inventory, hotbar, pause
 * screen, options and their sub-screens, recipe book, search boxes) is left
 * untouched. The Arcane Clash menus opened with the K / P key bindings are
 * custom screens and are not affected by this flag.</p>
 */
public final class ClientUiStyle {
    private ClientUiStyle() {
    }

    /** True while the local player is in creative mode. */
    public static boolean isCreativeMode() {
        Player player = Minecraft.getInstance().player;
        return player != null && player.isCreative();
    }

    /** True when vanilla pages should be rendered with their vanilla look. */
    public static boolean useVanillaScreens() {
        return isCreativeMode();
    }
}
