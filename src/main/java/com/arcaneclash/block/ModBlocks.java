package com.arcaneclash.block;

import com.arcaneclash.ArcaneClash;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Blocks and block entities used by the match modes.
 */
public final class ModBlocks {
    public static final StrongholdAltarBlock STRONGHOLD_ALTAR = Registry.register(
            BuiltInRegistries.BLOCK,
            ArcaneClash.id("cursed_stronghold_altar"),
            new StrongholdAltarBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F, 8.0F)
                    .noOcclusion()
                    .lightLevel(state -> 7))
    );

    public static final BlockEntityType<StrongholdAltarBlockEntity> STRONGHOLD_ALTAR_ENTITY =
            Registry.register(
                    BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ArcaneClash.id("cursed_stronghold_altar"),
                    // Fabric's builder widens BlockEntityType.BlockEntitySupplier,
                    // which is package-private in vanilla.
                    FabricBlockEntityTypeBuilder.create(
                            StrongholdAltarBlockEntity::new, STRONGHOLD_ALTAR).build()
            );

    public static final Item STRONGHOLD_ALTAR_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            ArcaneClash.id("cursed_stronghold_altar"),
            new BlockItem(STRONGHOLD_ALTAR, new Item.Properties())
    );

    private static boolean initialized;

    private ModBlocks() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        // Registration happens in the static initializers above.
    }

    /** Convenience check used while scanning the arena for capture points. */
    public static boolean isAltar(Block block) {
        return block == STRONGHOLD_ALTAR;
    }
}
