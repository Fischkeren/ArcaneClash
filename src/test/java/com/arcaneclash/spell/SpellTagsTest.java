package com.arcaneclash.spell;

import com.arcaneclash.ArcaneClash;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shield-matching metadata that the damage pipeline reads for every hit. */
class SpellTagsTest {
    @BeforeAll
    static void setUp() {
        SpellTags.init();
    }

    @Test
    void avadaShattersAndSukunaCutsThroughShields() {
        assertEquals(ShieldInteraction.SHATTER,
                SpellTags.interaction(ArcaneClash.id("avada_kedavra")));
        assertEquals(ShieldInteraction.PENETRATE,
                SpellTags.interaction(ArcaneClash.id("black_flash")));
        assertEquals(ShieldInteraction.PENETRATE,
                SpellTags.interaction(ArcaneClash.id("sukuna_dismantle")));
        assertEquals(ShieldInteraction.NORMAL,
                SpellTags.interaction(ArcaneClash.id("incendio")));
    }

    @Test
    void controlAndDamageTags() {
        assertEquals(SpellTag.CONTROL, SpellTags.tag(ArcaneClash.id("stupefy")));
        assertEquals(SpellTag.CONTROL, SpellTags.tag(ArcaneClash.id("imperio")));
        assertEquals(SpellTag.DAMAGE, SpellTags.tag(ArcaneClash.id("incendio")));
        assertEquals(SpellTag.DAMAGE, SpellTags.tag(ArcaneClash.id("yuji_heavy_strike")));
        assertEquals(SpellTag.CONTROL,
                SpellTags.tag(ArcaneClash.id("mahito_idle_transfiguration")));
    }

    @Test
    void basicSpellWhitelistSurvivesSilence() {
        assertTrue(SpellTags.isBase(ArcaneClash.id("alohomora")));
        assertTrue(SpellTags.isBase(ArcaneClash.id("cursed_energy_reinforcement")));
        assertFalse(SpellTags.isBase(ArcaneClash.id("incendio")));
        assertFalse(SpellTags.isBase(ArcaneClash.id("avada_kedavra")));
    }
}
