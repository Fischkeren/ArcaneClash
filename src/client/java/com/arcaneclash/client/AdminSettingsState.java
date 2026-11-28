package com.arcaneclash.client;

import com.arcaneclash.game.MatchMode;
import com.arcaneclash.net.AdminSettingsPayload;

/**
 * Client-side cache of the server admin settings, kept up to date by
 * {@link com.arcaneclash.net.AdminSettingsPayload}.
 */
public final class AdminSettingsState {
    private static boolean allowClassMenuBeforeStart = true;
    private static boolean autoOpenClassMenuBeforeStart = false;
    private static boolean showCombatHudBeforeStart = false;

    private static int teamSize = 5;
    private static int totalRounds = 6;
    private static boolean overtime = true;
    private static int blackUnlockRound = 3;
    private static boolean blackRandom = false;
    private static int blackUnlockInterval = 1;
    private static int ancientUnlockRound = 3;
    private static boolean ancientRandom = false;
    private static int ancientUnlockInterval = 1;
    private static boolean allowSkillsBeforeStart = false;
    private static int matchModeOrdinal = MatchMode.TEAM_DEATHMATCH.ordinal();
    private static int captureScore = 160;

    private AdminSettingsState() {
    }

    public static void set(AdminSettingsPayload payload) {
        allowClassMenuBeforeStart = payload.allowClassMenuBeforeStart();
        autoOpenClassMenuBeforeStart = payload.autoOpenClassMenuBeforeStart();
        showCombatHudBeforeStart = payload.showCombatHudBeforeStart();
        teamSize = payload.teamSize();
        totalRounds = payload.totalRounds();
        overtime = payload.overtime();
        blackUnlockRound = payload.blackUnlockRound();
        blackRandom = payload.blackRandom();
        blackUnlockInterval = payload.blackUnlockInterval();
        ancientUnlockRound = payload.ancientUnlockRound();
        ancientRandom = payload.ancientRandom();
        ancientUnlockInterval = payload.ancientUnlockInterval();
        allowSkillsBeforeStart = payload.allowSkillsBeforeStart();
        matchModeOrdinal = payload.matchMode();
        captureScore = payload.captureScore();
    }

    public static boolean allowClassMenuBeforeStart() {
        return allowClassMenuBeforeStart;
    }

    public static boolean autoOpenClassMenuBeforeStart() {
        return autoOpenClassMenuBeforeStart;
    }

    public static boolean showCombatHudBeforeStart() {
        return showCombatHudBeforeStart;
    }

    public static int teamSize() {
        return teamSize;
    }

    public static int totalRounds() {
        return totalRounds;
    }

    public static boolean overtime() {
        return overtime;
    }

    public static int blackUnlockRound() {
        return blackUnlockRound;
    }

    public static boolean blackRandom() {
        return blackRandom;
    }

    public static int blackUnlockInterval() {
        return blackUnlockInterval;
    }

    public static int ancientUnlockRound() {
        return ancientUnlockRound;
    }

    public static boolean ancientRandom() {
        return ancientRandom;
    }

    public static int ancientUnlockInterval() {
        return ancientUnlockInterval;
    }

    public static boolean allowSkillsBeforeStart() {
        return allowSkillsBeforeStart;
    }

    public static int matchModeOrdinal() {
        return matchModeOrdinal;
    }

    public static MatchMode matchMode() {
        return MatchMode.byOrdinal(matchModeOrdinal);
    }

    public static int captureScore() {
        return captureScore;
    }
}
