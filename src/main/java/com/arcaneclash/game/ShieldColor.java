package com.arcaneclash.game;

import com.arcaneclash.spell.SpellTag;
import net.minecraft.util.RandomSource;

/**
 * Color of an active shield. Red shields are broken by damage skills, yellow
 * shields by control skills.
 */
public enum ShieldColor {
    NONE,
    RED,
    YELLOW;

    public boolean matches(SpellTag tag) {
        return switch (this) {
            case RED -> tag == SpellTag.DAMAGE;
            case YELLOW -> tag == SpellTag.CONTROL;
            default -> false;
        };
    }

    public static ShieldColor random(RandomSource random) {
        return random.nextBoolean() ? RED : YELLOW;
    }
}
