package com.arcaneclash.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

/**
 * Inventory screen rendered with the same dark teal / gold language as the
 * E-key game menu. The vanilla container logic and slot interaction are kept.
 */
public final class ArcaneInventoryScreen extends InventoryScreen {
    public ArcaneInventoryScreen(Player player) {
        super(player);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY,
                                 float partialTick) {
        MenuTheme.drawBackdrop(graphics, width, height, 1.0F);
        // AbstractContainerScreen normally calls renderBg from its own
        // renderBackground; our override must do it explicitly.
        renderBg(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        MenuTheme.drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight, true);

        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0x66060C0D);
            graphics.fill(x, y, x + 16, y + 16, 0x33202C2E);
        }

        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                    leftPos + 26, topPos + 8, leftPos + 75, topPos + 78, 30,
                    0.0625F, (float) mouseX, (float) mouseY, minecraft.player);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, MenuTheme.TEXT, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ThemedHotbar.renderOverlay(graphics);
    }
}
