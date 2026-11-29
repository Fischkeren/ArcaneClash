package com.arcaneclash.spell;

/**
 * How a spell interacts with the target's shield.
 */
public enum ShieldInteraction {
    /** Normal hit: blocked while shield remains. */
    NORMAL,
    /** Shield still takes damage, but the hit also reaches health. */
    PENETRATE,
    /** Instantly destroys the shield and applies the break lock. */
    SHATTER
}
