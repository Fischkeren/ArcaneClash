package com.arcaneclash.mixin.client;

import com.arcaneclash.client.ClientUiStyle;
import com.arcaneclash.client.MenuTheme;
import com.arcaneclash.client.ThemedHotbar;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the creative inventory background texture with the E-key menu
 * panel. Tabs, search, scrolling and item slots keep working.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryThemeMixin {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    private int getTabX(CreativeModeTab tab) {
        throw new AssertionError();
    }

    @WrapOperation(
            method = "renderBg",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"
            )
    )
    private void arcaneClash$themeCreativeBackground(GuiGraphics graphics,
                                                     ResourceLocation texture,
                                                     int x, int y, int u, int v,
                                                     int width, int height,
                                                     Operation<Void> original) {
        if (ClientUiStyle.useVanillaScreens()) {
            original.call(graphics, texture, x, y, u, v, width, height);
            return;
        }
        MenuTheme.drawPanel(graphics, x, y, width, height, true);
        AbstractContainerMenu menu = ((AbstractContainerScreenAccessor) (Object) this)
                .arcaneClash$getMenu();
        if (menu == null) {
            return;
        }
        for (Slot slot : menu.slots) {
            if (slot.x < 0 || slot.y < 0
                    || slot.x + 16 > width || slot.y + 16 > height) {
                continue;
            }
            int sx = x + slot.x;
            int sy = y + slot.y;
            graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0x66060C0D);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0x33202C2E);
        }
    }

    @Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$themeCreativeLabels(GuiGraphics graphics,
                                                 int mouseX, int mouseY, CallbackInfo ci) {
        if (ClientUiStyle.useVanillaScreens()) {
            return;
        }
        if (selectedTab != null && selectedTab.showTitle()) {
            graphics.drawString(Minecraft.getInstance().font,
                    selectedTab.getDisplayName(), 8, 6, MenuTheme.TEXT, false);
        }
        ci.cancel();
    }

    @Inject(method = "renderTabButton", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$themeCreativeTab(GuiGraphics graphics,
                                              CreativeModeTab tab, CallbackInfo ci) {
        if (ClientUiStyle.useVanillaScreens()) {
            return;
        }
        // Fabric pages: only draw the tabs that belong to the current page,
        // otherwise custom tabs and vanilla tabs overlap.
        FabricCreativeInventoryScreen fabric =
                (FabricCreativeInventoryScreen) (Object) this;
        if (fabric.getPage(tab) != fabric.getCurrentPage()) {
            ci.cancel();
            return;
        }

        AbstractContainerScreenAccessor accessor =
                (AbstractContainerScreenAccessor) (Object) this;
        int left = accessor.arcaneClash$getLeftPos();
        int top = accessor.arcaneClash$getTopPos();
        int imageHeight = accessor.arcaneClash$getImageHeight();
        boolean topRow = tab.row() == CreativeModeTab.Row.TOP;

        int x = left + getTabX(tab);
        int y = topRow ? top - 28 : top + imageHeight - 4;
        boolean selected = tab == selectedTab;

        graphics.fill(x - 1, y - 1, x + 27, y + 33,
                selected ? MenuTheme.GOLD : 0xFF3D5558);
        graphics.fill(x, y, x + 26, y + 32,
                selected ? 0xE63A3320 : 0xCC121D1F);
        graphics.renderItem(tab.getIconItem(), x + 5, y + (topRow ? 9 : 7));
        ci.cancel();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void arcaneClash$renderCreativeHotbar(GuiGraphics graphics,
                                                  int mouseX, int mouseY,
                                                  float partialTick, CallbackInfo ci) {
        if (ClientUiStyle.useVanillaScreens()) {
            return;
        }
        ThemedHotbar.renderOverlay(graphics);
    }
}
