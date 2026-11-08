package com.arcaneclash.item;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.Faction;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * The five wands. Wizard houses each get their own model; every Death Eater
 * uses the same wand. They are handed out at match start.
 *
 * <p>All five use the same combat profile: attack speed 2 and attack damage 4
 * as the final displayed values (the player's base values are 4.0 and 1.0,
 * hence the -2.0 / +3.0 modifiers).</p>
 */
public final class WandItems {
    private static final ItemAttributeModifiers WAND_ATTRIBUTES =
            ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE,
                            new AttributeModifier(ArcaneClash.id("wand_attack_damage"),
                                    3.0, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED,
                            new AttributeModifier(ArcaneClash.id("wand_attack_speed"),
                                    -2.0, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build();

    public static final Item GRYFFINDOR = register("gryffindor_wand");
    public static final Item SLYTHERIN = register("slytherin_wand");
    public static final Item RAVENCLAW = register("ravenclaw_wand");
    public static final Item HUFFLEPUFF = register("hufflepuff_wand");
    public static final Item DEATH_EATER = register("death_eater_wand");

    public static final List<Item> ALL = List.of(
            GRYFFINDOR, SLYTHERIN, RAVENCLAW, HUFFLEPUFF, DEATH_EATER
    );

    public static final CreativeModeTab TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ArcaneClash.id("wands"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.arcane_clash.wands"))
                    .icon(() -> new ItemStack(GRYFFINDOR))
                    .displayItems((parameters, output) -> ALL.forEach(output::accept))
                    .build()
    );

    private static boolean initialized;

    private WandItems() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
    }

    private static Item register(String id) {
        return Registry.register(
                BuiltInRegistries.ITEM,
                ArcaneClash.id(id),
                new Item(new Item.Properties().stacksTo(1).attributes(WAND_ATTRIBUTES))
        );
    }

    public static Item forClass(PlayerClass playerClass) {
        if (playerClass == null) {
            return null;
        }
        if (playerClass.faction() == Faction.DEATH_EATER) {
            return DEATH_EATER;
        }
        if (playerClass.faction() != Faction.WIZARD) {
            return null;
        }
        return switch (playerClass.house()) {
            case GRYFFINDOR -> GRYFFINDOR;
            case SLYTHERIN -> SLYTHERIN;
            case RAVENCLAW -> RAVENCLAW;
            case HUFFLEPUFF -> HUFFLEPUFF;
            case NONE -> null;
        };
    }

    public static boolean isWand(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ALL.contains(stack.getItem());
    }
}
