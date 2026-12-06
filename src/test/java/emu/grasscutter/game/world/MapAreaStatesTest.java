// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit d25abd34
package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class MapAreaStatesTest {
    @Test
    void configuredAreasAreOpenUnlessAQuestSetThem() {
        var states = MapAreaStates.forPlayer(Map.of(2, false), List.of(1, 2, 3));
        assertEquals(Map.of(1, true, 2, false, 3, true), states);
    }

    @Test
    void anAreaOutsideTheTableKeepsTheStateAQuestGaveIt() {
        var states = MapAreaStates.forPlayer(Map.of(500, false), List.of(1));
        assertEquals(Map.of(1, true, 500, false), states);
    }
}
