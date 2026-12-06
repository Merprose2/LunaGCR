package emu.grasscutter.game.activity.leylinechallenge;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit abb1ac9

/**
 * Resolves the Stygian Onslaught boss monster of a round from the boss icon of its level config.
 * Returns 0 for a boss without a known mapping (the caller then uses its default boss).
 */
public final class StygianBossRoster {
    // Schedule 5269012 bosses by tier (difficulties 1..3 share tier 0; 4 -> 1, 5 -> 2, 6 -> 3).
    private static final int[][] SCHEDULE_12_MONSTERS = {
        {25139002, 24090501, 25135202},
        {25139003, 24090502, 25135205},
        {25139004, 24090503, 25135206},
        {25139005, 24090504, 25135207}
    };

    private StygianBossRoster() {}

    public static int monster(int difficulty, String icon) {
        if (difficulty < 1 || difficulty > 6) {
            throw new IllegalArgumentException("Invalid difficulty: " + difficulty);
        }
        if (icon == null) {
            return 0;
        }
        int boss =
                icon.contains("Karzelek")
                        ? 0
                        : icon.contains("DragonCollar")
                                ? 1
                                : icon.contains("Snegurochka_Contessa") ? 2 : -1;
        if (boss < 0) {
            return 0;
        }
        return SCHEDULE_12_MONSTERS[Math.max(0, difficulty - 3)][boss];
    }
}
