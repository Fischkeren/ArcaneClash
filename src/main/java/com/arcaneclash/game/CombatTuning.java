package com.arcaneclash.game;

/**
 * Central combat tuning values for the V1.1 balance document.
 * Keep these in sync with docs/balance_v1.1.md before changing gameplay code.
 */
public final class CombatTuning {
    private CombatTuning() {
    }

    // Health / resources.
    public static final double RESOURCE_CAP = 100.0;
    public static final double MANA_REGEN_PER_SECOND = 8.0;
    public static final double CURSED_ENERGY_REGEN_PER_SECOND = 7.0;
    public static final double CURSED_ENERGY_OVERDRAFT_FLOOR = -30.0;

    // Resilience and stun.
    public static final double BASE_RESILIENCE = 100.0;
    public static final double RESILIENCE_REGEN_PER_SECOND = 25.0;
    public static final int RESILIENCE_REGEN_DELAY_TICKS = 20;
    public static final double CONTROL_REDUCTION_CAP = 0.60;
    public static final int LIGHT_STUN_TICKS = 7;
    public static final int HEAVY_STUN_TICKS = 16;
    public static final int DAZE_STUN_TICKS = 28;
    public static final int STUN_EXTENSION_TICKS = 2;
    public static final int STUN_MAX_EXTENSION_TICKS = 8;
    public static final int STUN_IMMUNITY_TICKS = 10;

    public static final double RESILIENCE_BASIC_HIT = 10.0;
    public static final double RESILIENCE_LIGHT_HIT = 18.0;
    public static final double RESILIENCE_HEAVY_HIT = 35.0;
    public static final double RESILIENCE_ULTIMATE_HIT = 60.0;
    public static final double RESILIENCE_DOMAIN_TICK = 8.0;
    public static final double RESILIENCE_BLACK_FLASH = 40.0;
    /** Yuji's charged melee Black Flash chance when no ultimate charges remain. */
    public static final float BLACK_FLASH_CHANCE = 0.15F;
    /** Guaranteed Black Flash charges granted by Yuji's ultimate. */
    public static final int BLACK_FLASH_ULT_CHARGES = 3;

    // Domains.
    public static final int DOMAIN_DURATION_TICKS = 160;
    public static final int DOMAIN_WEAKNESS_TICKS = 200;
    public static final double DOMAIN_CLASH_POWER_GAP = 10.0;

    // Shields.
    public static final double SHIELD_CAPACITY = 150.0;
    public static final int SHIELD_DURATION_TICKS = 120;
    public static final int SHIELD_COOLDOWN_TICKS = 280;
    public static final int SHIELD_BREAK_LOCK_TICKS = 60;
    public static final double SHIELD_BASIC_DAMAGE = 20.0;
    public static final double SHIELD_MATCH_DAMAGE = 75.0;
    public static final double SHIELD_MISMATCH_DAMAGE = 50.0;
    /** A hit is "behind" the shield when the horizontal dot product is below this. */
    public static final double SHIELD_BACK_DOT = 0.0;
}
