package com.arcaneclash.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the vanilla hotbar with the E-key menu visual language: dark teal
 * cards, soft borders and a gold selected slot. The vanilla hotbar is
 * cancelled by {@code GuiHudMixin}.
 */
public final class ThemedHotbar {
    private static final int SLOT_COUNT = 9;
    private static final int SLOT_STEP = 20;
    private static final int GOLD = MenuTheme.GOLD;

    private static final int PANEL_BORDER = 0xFF243638;
    private static final int PANEL = 0xE6121D1F;
    private static final int SLOT_BORDER = 0xFF2E4144;
    private static final int SLOT_BG = 0xCC0E1719;
    private static final int SLOT_SELECTED_BG = 0xE63A3320;

    private ThemedHotbar() {
    }

    public static boolean shouldReplace() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null
                && !client.options.hideGui
                && client.screen == null
                && !client.player.isSpectator()
                && !ClientUiStyle.useVanillaScreens();
    }

    public static void render(GuiGraphics graphics) {
        if (!shouldReplace()) {
            return;
        }
        renderInternal(graphics);
    }

    /**
     * Draws the hotbar on top of a menu screen (inventory, E menu, pause
     * menu) where the vanilla HUD is hidden by the menu backdrop.
     */
    public static void renderOverlay(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui
                || client.player.isSpectator()
                || ClientUiStyle.useVanillaScreens()) {
            return;
        }
        renderInternal(graphics);
    }

    private static void renderInternal(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        int hotbarX = graphics.guiWidth() / 2 - 91;
        int hotbarY = graphics.guiHeight() - 22;

        // Panel backing.
        graphics.fill(hotbarX - 2, hotbarY - 2, hotbarX + 184, hotbarY + 23,
                PANEL_BORDER);
        graphics.fill(hotbarX - 1, hotbarY - 1, hotbarX + 183, hotbarY + 22, PANEL);
        graphics.fill(hotbarX - 1, hotbarY - 1, hotbarX + 183, hotbarY, GOLD);

        int selected = player.getInventory().selected;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            int x = hotbarX + 1 + slot * SLOT_STEP;
            int y = hotbarY + 1;
            boolean isSelected = slot == selected;

            if (isSelected) {
                graphics.fill(x - 2, y - 2, x + 20, y + 20, GOLD);
            } else {
                graphics.fill(x - 1, y - 1, x + 19, y + 19, SLOT_BORDER);
            }
            graphics.fill(x, y, x + 18, y + 18,
                    isSelected ? SLOT_SELECTED_BG : SLOT_BG);

            ItemStack stack = player.getInventory().items.get(slot);
            if (!stack.isEmpty()) {
                graphics.renderItem(player, stack, x + 2, y + 2, slot);
                graphics.renderItemDecorations(client.font, stack, x + 2, y + 2);
            }
        }

        // Offhand slot, following vanilla left/right placement.
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) {
            boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
            int x = left ? hotbarX - 29 : hotbarX + 182;
            int y = hotbarY - 1;
            graphics.fill(x - 1, y - 1, x + 29, y + 23, SLOT_BORDER);
            graphics.fill(x, y, x + 28, y + 22, SLOT_BG);

            int itemX = left ? x + 3 : x + 10;
            graphics.renderItem(player, offhand, itemX, y + 4, 40);
            graphics.renderItemDecorations(client.font, offhand, itemX, y + 4);
        }
    }
}
