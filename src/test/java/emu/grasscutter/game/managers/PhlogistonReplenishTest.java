package emu.grasscutter.game.managers;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit f03c07e9 (PhlogistonTransPointReplenishTest).
class PhlogistonReplenishTest {
    @Test
    void refillsOnlyAtUnlockedNatlanWaypoints() {
        assertTrue(SotSManager.shouldReplenishPhlogiston(true, true, false, "TransPointNormal"));
        assertFalse(SotSManager.shouldReplenishPhlogiston(false, true, false, "TransPointNormal"));
        assertFalse(SotSManager.shouldReplenishPhlogiston(true, false, false, "TransPointNormal"));
        assertFalse(SotSManager.shouldReplenishPhlogiston(true, true, true, "TransPointNormal"));
        assertFalse(SotSManager.shouldReplenishPhlogiston(true, true, false, "DungeonEntry"));
        assertFalse(SotSManager.shouldReplenishPhlogiston(true, true, false, null));
    }
}
