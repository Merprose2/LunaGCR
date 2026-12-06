// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commits d25abd34 and 250297da
package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class ExecQuestVarAndVehicleTest {
    @Test
    void batchSetQuestVarParsesSingleAndListForms() {
        assertArrayEquals(new int[][] {{1}, {1}}, ExecBatchSetQuestVar.parse(5, "1", "1"));
        assertArrayEquals(new int[][] {{1, 2, 3}, {0, 0, 7}}, ExecBatchSetQuestVar.parse(5, "1,2,3", "0,0,7"));
        assertArrayEquals(new int[][] {{0, 1}, {0, 0}}, ExecBatchSetQuestVar.parse(5, "0,1", "0,0"));
    }

    @Test
    void batchSetQuestVarRejectsBadInputWithoutPartialResults() {
        assertNull(ExecBatchSetQuestVar.parse(5, "1,2", "1"));
        assertNull(ExecBatchSetQuestVar.parse(5, "1,5", "1,1")); // slot 5 does not exist
        assertNull(ExecBatchSetQuestVar.parse(5, "-1", "1"));
        assertNull(ExecBatchSetQuestVar.parse(5, "a", "1"));
        assertNull(ExecBatchSetQuestVar.parse(5, null, "1"));
    }

    @Test
    void exitVehicleGadgetFilter() {
        assertEquals(0, ExecExitVehicle.parseGadgetId());
        assertEquals(0, ExecExitVehicle.parseGadgetId((String[]) null));
        assertEquals(45004101, ExecExitVehicle.parseGadgetId("45004101"));
        assertEquals(-1, ExecExitVehicle.parseGadgetId("x"));
        assertEquals(-1, ExecExitVehicle.parseGadgetId("-3"));
        assertEquals(-1, ExecExitVehicle.parseGadgetId("1", "2"));
    }
}
