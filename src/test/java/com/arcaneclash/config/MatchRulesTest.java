package com.arcaneclash.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure match-format rules; no Minecraft bootstrap required. */
class MatchRulesTest {
    @Test
    void firstToWinIsHalfPlusOne() {
        assertEquals(2, MatchRules.firstToWin(2));
        assertEquals(3, MatchRules.firstToWin(4));
        assertEquals(4, MatchRules.firstToWin(6));
        assertEquals(5, MatchRules.firstToWin(8));
        assertEquals(6, MatchRules.firstToWin(10));
        assertEquals(7, MatchRules.firstToWin(12));
        assertEquals(13, MatchRules.firstToWin(24));
    }

    @Test
    void roundOptionsAreAcceptedAndOthersRejected() {
        for (int option : MatchRules.TOTAL_ROUND_OPTIONS) {
            assertTrue(MatchRules.isValidTotalRounds(option));
        }
        assertFalse(MatchRules.isValidTotalRounds(0));
        assertFalse(MatchRules.isValidTotalRounds(3));
        assertFalse(MatchRules.isValidTotalRounds(14));
        assertFalse(MatchRules.isValidTotalRounds(26));
    }

    @Test
    void defaultUnlockMatchesTheDesignTable() {
        assertEquals(new MatchRules.UnlockDefault(1, false, 1), MatchRules.defaultUnlock(2));
        assertEquals(new MatchRules.UnlockDefault(2, false, 1), MatchRules.defaultUnlock(4));
        assertEquals(new MatchRules.UnlockDefault(3, false, 1), MatchRules.defaultUnlock(6));
        assertEquals(new MatchRules.UnlockDefault(4, false, 1), MatchRules.defaultUnlock(8));
        assertEquals(new MatchRules.UnlockDefault(5, false, 1), MatchRules.defaultUnlock(10));
        assertEquals(new MatchRules.UnlockDefault(3, true, 1), MatchRules.defaultUnlock(12));
        assertEquals(new MatchRules.UnlockDefault(4, true, 2), MatchRules.defaultUnlock(24));
    }

    @Test
    void overtimeUsesSixRoundBlocksWithFourWins() {
        assertEquals(6, MatchRules.OVERTIME_ROUNDS);
        assertEquals(4, MatchRules.OVERTIME_WINS);
    }
}
