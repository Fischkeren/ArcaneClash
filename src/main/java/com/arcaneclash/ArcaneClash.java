package com.arcaneclash;

import com.arcaneclash.block.ModBlocks;
import com.arcaneclash.classsystem.ClassCatalog;
import com.arcaneclash.classsystem.ClassRegistry;
import com.arcaneclash.classsystem.Passives;
import com.arcaneclash.command.ArcaneClashCommands;
import com.arcaneclash.config.ConfigManager;
import com.arcaneclash.debug.VfxDemo;
import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.entity.PlayerDummyEntity;
import com.arcaneclash.entity.vfx.SpellVfxEntity;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.item.AdminItems;
import com.arcaneclash.item.WandItems;
import com.arcaneclash.map.ServerMapStore;
import com.arcaneclash.net.ModNetworking;
import com.arcaneclash.sound.ModSounds;
import com.arcaneclash.spell.SpellCatalog;
import com.arcaneclash.spell.SpellRegistry;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Arcane Clash - a team based arena battle mod with selectable classes,
 * spell casting and a match state machine.
 */
public final class ArcaneClash implements ModInitializer {
    public static final String MOD_ID = "arcane_clash";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ConfigManager.load();
        PlayerDummyEntity.init();
        NaginiEntity.init();
        SpellVfxEntity.init();
        ModBlocks.init();
        AdminItems.init();
        WandItems.init();
        ModSounds.init();
        SpellCatalog.init();
        Passives.init();
        ClassCatalog.init();
        ModNetworking.init();
        ServerMapStore.init();
        MatchManager.INSTANCE.init();
        ArcaneClashCommands.init();
        VfxDemo.init();

        LOGGER.info("Arcane Clash initialized: {} classes, {} spells",
                ClassRegistry.all().size(), SpellRegistry.all().size());
    }
}
