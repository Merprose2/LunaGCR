// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 7dfeeee8
package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.utils.Utils;

/**
 * [index, low, high]: random quest variable over the closed range [low, high]. RANDOM_QUEST_VAR
 * keeps its half open range.
 */
@QuestValueExec(QuestExec.QUEST_EXEC_RANDOM_CLOSED_QUEST_VAR)
public final class ExecRandomClosedQuestVar extends QuestExecHandler {
    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        if (paramStr == null || paramStr.length != 3) return false;
        final int index;
        final int low;
        final int high;
        try {
            index = Integer.parseInt(paramStr[0].trim());
            low = Integer.parseInt(paramStr[1].trim());
            high = Integer.parseInt(paramStr[2].trim());
        } catch (NumberFormatException e) {
            return false;
        }
        var main = quest.getMainQuest();
        if (!main.hasQuestVarSlot(index) || low > high) return false;
        // The widened bound also supports a closed range ending at Integer.MAX_VALUE.
        main.setQuestVar(index, (int) Utils.random.nextLong(low, (long) high + 1));
        return true;
    }
}
