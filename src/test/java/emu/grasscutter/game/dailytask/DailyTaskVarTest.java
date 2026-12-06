// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 6c69d056
package emu.grasscutter.game.dailytask;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class DailyTaskVarTest {
    @Test
    void variablesDefaultToZeroAndAreKeptPerTaskAndIndex() {
        var manager = new DailyTaskManager();
        assertEquals(0, manager.getDailyTaskVar(24900, 1));
        manager.setDailyTaskVar(24900, 1, 5);
        manager.setDailyTaskVar(24900, 3, 9);
        manager.setDailyTaskVar(42140, 1, 2);
        assertEquals(5, manager.getDailyTaskVar(24900, 1));
        assertEquals(9, manager.getDailyTaskVar(24900, 3));
        assertEquals(2, manager.getDailyTaskVar(42140, 1));
        assertEquals(0, manager.getDailyTaskVar(42140, 0));
    }

    @Test
    void incrementAndDecrementReturnTheNewValue() {
        var manager = new DailyTaskManager();
        assertEquals(1, manager.incDailyTaskVar(1, 1, 1));
        assertEquals(5, manager.incDailyTaskVar(1, 1, 4));
        assertEquals(3, manager.decDailyTaskVar(1, 1, 2));
        assertEquals(-1, manager.decDailyTaskVar(1, 0, 1));
    }
}
