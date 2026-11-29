package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.classsystem.PlayerClass;
import com.arcaneclash.game.Faction;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Shared rules for which spells a class may learn during a match.
 *
 * <ul>
 *     <li>Wizards: the public wizard pool plus the ancient spells unlocked by
 *     the match's unlock schedule. Black magic is permanently unavailable.</li>
 *     <li>Death Eaters: the public wizard pool plus the black spells unlocked
 *     by the match's unlock schedule. Ancient magic is never available.</li>
 *     <li>Jujutsu: the public jujutsu pool, unlocked from the start. The
 *     character's innate/ultimate skill is class-bound and always unlocked.</li>
 * </ul>
 *
 * <p>The unlocked sets are owned by the match (server) and mirrored to the
 * client; they are determined by the configurable unlock schedule rather than
 * by a hardcoded round number.</p>
 */
public final class SpellAccess {
    private SpellAccess() {
    }

    /** Spells that may be equipped in one of the four skill slots. */
    public static List<ResourceLocation> learnable(PlayerClass playerClass,
                                                   Collection<ResourceLocation> unlockedBlack,
                                                   Collection<ResourceLocation> unlockedAncient) {
        return selectableOnly(collect(playerClass, unlockedBlack, unlockedAncient),
                playerClass);
    }

    /**
     * Everything shown in the spell pool, including view-only entries such as
     * Black Flash that can never be equipped.
     */
    public static List<ResourceLocation> viewable(PlayerClass playerClass,
                                                  Collection<ResourceLocation> unlockedBlack,
                                                  Collection<ResourceLocation> unlockedAncient) {
        return classBoundOnly(collect(playerClass, unlockedBlack, unlockedAncient),
                playerClass);
    }

    private static List<ResourceLocation> collect(PlayerClass playerClass,
                                                  Collection<ResourceLocation> unlockedBlack,
                                                  Collection<ResourceLocation> unlockedAncient) {
        List<ResourceLocation> result = new ArrayList<>();
        if (playerClass == null) {
            return result;
        }
        switch (playerClass.faction()) {
            case WIZARD -> {
                addPool(result, Faction.WIZARD);
                addAll(result, unlockedAncient);
            }
            case DEATH_EATER -> {
                addPool(result, Faction.WIZARD);
                addAll(result, unlockedBlack);
            }
            case JUJUTSU -> addPool(result, Faction.JUJUTSU);
            case MUGGLE -> addPool(result, Faction.MUGGLE);
        }
        return result;
    }

    private static List<ResourceLocation> selectableOnly(List<ResourceLocation> spellIds,
                                                         PlayerClass playerClass) {
        List<ResourceLocation> result = new ArrayList<>(spellIds.size());
        for (ResourceLocation id : spellIds) {
            Spell spell = SpellRegistry.get(id);
            if (spell != null && spell.selectable()
                    && spell.canUseClass(playerClass)) {
                result.add(id);
            }
        }
        return result;
    }

    private static List<ResourceLocation> classBoundOnly(List<ResourceLocation> spellIds,
                                                         PlayerClass playerClass) {
        List<ResourceLocation> result = new ArrayList<>(spellIds.size());
        for (ResourceLocation id : spellIds) {
            Spell spell = SpellRegistry.get(id);
            if (spell != null && spell.canUseClass(playerClass)) {
                result.add(id);
            }
        }
        return result;
    }

    public static boolean isLearnable(PlayerClass playerClass,
                                      Collection<ResourceLocation> unlockedBlack,
                                      Collection<ResourceLocation> unlockedAncient,
                                      ResourceLocation spellId) {
        return spellId != null && learnable(playerClass, unlockedBlack, unlockedAncient)
                .contains(spellId);
    }

    /** All black-magic spells, whether unlocked yet or not. */
    public static List<ResourceLocation> blackPool() {
        SpellPool pool = SpellPoolRegistry.get(Faction.DEATH_EATER);
        return pool == null ? List.of() : pool.spells();
    }

    /** All ancient-magic spells, whether unlocked yet or not. */
    public static List<ResourceLocation> ancientPool() {
        SpellPool pool = SpellPoolRegistry.get(ArcaneClash.id("ancient"));
        return pool == null ? List.of() : pool.spells();
    }

    private static void addPool(List<ResourceLocation> result, Faction faction) {
        SpellPool pool = SpellPoolRegistry.get(faction);
        if (pool == null) {
            return;
        }
        addAll(result, pool.spells());
    }

    private static void addAll(List<ResourceLocation> result,
                               Collection<ResourceLocation> spellIds) {
        for (ResourceLocation id : spellIds) {
            if (!result.contains(id)) {
                result.add(id);
            }
        }
    }
}
