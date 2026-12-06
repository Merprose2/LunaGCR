// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit d25abd34
package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

/**
 * [indexes, values]: sets several quest variables of the main quest at once. Both parameters are
 * comma separated lists of the same length; a single pair such as ["1", "1"] is the one element case.
 */
@QuestValueExec(QuestExec.QUEST_EXEC_BATCH_SET_QUEST_VAR)
public final class ExecBatchSetQuestVar extends QuestExecHandler {
    /** Parses both lists; null when they are malformed, differ in length or name a missing slot. */
    static int[][] parse(int slots, String indexes, String values) {
        if (indexes == null || values == null) return null;
        String[] idx = indexes.split(",");
        String[] val = values.split(",");
        if (idx.length != val.length) return null;
        int[][] out = new int[2][idx.length];
        try {
            for (int i = 0; i < idx.length; i++) {
                out[0][i] = Integer.parseInt(idx[i].trim());
                out[1][i] = Integer.parseInt(val[i].trim());
                if (out[0][i] < 0 || out[0][i] >= slots) return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return out;
    }

    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        if (paramStr == null || paramStr.length < 2) return false;
        var mainQuest = quest.getMainQuest();
        // Validate everything first so a bad entry does not leave the variables half written.
        var parsed = parse(mainQuest.getQuestVars().length, paramStr[0], paramStr[1]);
        if (parsed == null) return false;
        for (int i = 0; i < parsed[0].length; i++) {
            mainQuest.setQuestVar(parsed[0][i], parsed[1][i]);
        }
        return true;
    }
}
