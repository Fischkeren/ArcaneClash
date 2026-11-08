package com.arcaneclash.config;

/**
 * Match-format constants shared by the server rules and the client admin UI.
 *
 * <p>A match has a fixed number of regulation rounds; the first team to
 * {@code totalRounds / 2 + 1} round wins takes it. When regulation ends tied
 * and overtime is enabled, CS2-style overtime continues in six-round blocks:
 * the first team to four additional wins takes the block, and a tied block
 * starts another one.</p>
 */
public final class MatchRules {
    /** Round counts selectable in the admin backend and {@code /ac game rounds}. */
    public static final int[] TOTAL_ROUND_OPTIONS = {2, 4, 6, 8, 10, 12, 24};

    public static final int OVERTIME_ROUNDS = 6;
    public static final int OVERTIME_WINS = 4;

    private MatchRules() {
    }

    public static boolean isValidTotalRounds(int totalRounds) {
        for (int option : TOTAL_ROUND_OPTIONS) {
            if (option == totalRounds) {
                return true;
            }
        }
        return false;
    }

    public static int firstToWin(int totalRounds) {
        return totalRounds / 2 + 1;
    }

    /**
     * Default unlock schedule for a round count. Both black magic and ancient
     * magic share the same schedule:
     * <ul>
     *     <li>2 rounds: all at round 1</li>
     *     <li>4 rounds: all at round 2</li>
     *     <li>6 rounds: all at round 3</li>
     *     <li>8 rounds: all at round 4</li>
     *     <li>10 rounds: all at round 5</li>
     *     <li>12 rounds: one random spell at round 3, then one each round</li>
     *     <li>24 rounds: one random spell at round 4, then one every 2 rounds</li>
     * </ul>
     */
    public static UnlockDefault defaultUnlock(int totalRounds) {
        return switch (totalRounds) {
            case 2 -> new UnlockDefault(1, false, 1);
            case 4 -> new UnlockDefault(2, false, 1);
            case 6 -> new UnlockDefault(3, false, 1);
            case 8 -> new UnlockDefault(4, false, 1);
            case 10 -> new UnlockDefault(5, false, 1);
            case 12 -> new UnlockDefault(3, true, 1);
            case 24 -> new UnlockDefault(4, true, 2);
            default -> new UnlockDefault(Math.max(1, totalRounds / 2), false, 1);
        };
    }

    /** {@code unlockRound == 0} means the school is never unlocked. */
    public record UnlockDefault(int unlockRound, boolean random, int interval) {
    }
}
