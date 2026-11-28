package com.arcaneclash.item;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.block.ModBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Admin creative tab: capture point altar and its adjuster tool.
 */
public final class AdminItems {
    public static final Item CAPTURE_POINT_ADJUSTER = Registry.register(
            BuiltInRegistries.ITEM,
            ArcaneClash.id("capture_point_adjuster"),
            new CapturePointAdjusterItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC))
    );

    public static final CreativeModeTab TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ArcaneClash.id("admin"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.arcane_clash.admin"))
                    .icon(() -> new ItemStack(CAPTURE_POINT_ADJUSTER))
                    .displayItems((parameters, output) -> {
                        output.accept(CAPTURE_POINT_ADJUSTER);
                        output.accept(ModBlocks.STRONGHOLD_ALTAR_ITEM);
                    })
                    .build()
    );

    private static boolean initialized;

    private AdminItems() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
    }
}
