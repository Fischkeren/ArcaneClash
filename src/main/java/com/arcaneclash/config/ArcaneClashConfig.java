package com.arcaneclash.config;

import com.arcaneclash.game.MatchMode;

/**
 * Persisted configuration. Stored as JSON in the Fabric config directory so
 * server owners can edit arena bounds, spawns and match rules without code.
 */
public final class ArcaneClashConfig {
    public String arenaDimension = "minecraft:overworld";

    /** [x, y, z] of the first arena corner, or null when unset. */
    public double[] arenaMin;
    /** [x, y, z] of the opposite arena corner, or null when unset. */
    public double[] arenaMax;

    public double[] redSpawn;
    public double[] blueSpawn;
    public double[] spectatorSpawn;

    /**
     * Name of the saved map (file under {@code <world>/arcane_clash_maps/})
     * whose bounds are currently active. Null/blank = manual arena corners.
     */
    public String activeMap;

    public int teamSize = 5;
    public int countdownSeconds = 10;
    public int roundEndSeconds = 5;
    public int postGameSeconds = 10;
    /** Round time limit in seconds; 0 disables the timeout. */
    public int roundTimeSeconds = 300;
    /** Start the countdown automatically when both teams reach teamSize. */
    public boolean autoStartWhenFull = true;
    /** Grace period for reconnecting players during a live match. */
    public int reconnectGraceSeconds = 60;
    /** Playable mode: team deathmatch, single capture point or multi shell. */
    public MatchMode matchMode = MatchMode.TEAM_DEATHMATCH;
    /** Capture progress needed to complete a point (capture modes only). */
    public int captureScore = 160;

    /**
     * Regulation round count. One of {@link MatchRules#TOTAL_ROUND_OPTIONS};
     * the first team to {@code totalRounds / 2 + 1} round wins takes the match.
     */
    public int totalRounds = 6;
    /** CS2-style overtime when regulation ends tied. */
    public boolean overtime = true;
    public boolean clearInventory = true;

    /** Round in which black magic first unlocks; 0 = never. */
    public int blackUnlockRound = 3;
    /** True = unlock one random black spell per interval; false = unlock all. */
    public boolean blackRandom = false;
    public int blackUnlockInterval = 1;

    /** Round in which ancient magic first unlocks; 0 = never. */
    public int ancientUnlockRound = 3;
    /** True = unlock one random ancient spell per interval; false = unlock all. */
    public boolean ancientRandom = false;
    public int ancientUnlockInterval = 1;

    /** Admin switch: may players open the class menu before the match starts? */
    public boolean allowClassMenuBeforeStart = true;

    /** Admin switch: automatically open the class menu GUI when a player joins/waiting. */
    public boolean autoOpenClassMenuBeforeStart = false;

    /**
     * Admin switch: show the custom combat HUD before the match starts.
     * During a match the HUD is always visible.
     */
    public boolean showCombatHudBeforeStart = false;

    /**
     * Admin switch: allow casting spells before the match starts (lobby /
     * waiting / countdown). Damage rules stay unchanged; participants are not
     * eliminated outside a live round.
     */
    public boolean allowSkillsBeforeStart = false;
}
