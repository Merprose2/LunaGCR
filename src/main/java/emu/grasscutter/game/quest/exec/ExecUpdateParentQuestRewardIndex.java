// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit bc54fe03
package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

/**
 * [rewardIndex(, 0)]: picks which entry of the main quest's reward list is granted when it
 * finishes. The quest finishing applies it before the rewards go out (see GameQuest), this handler
 * covers every other place the exec can appear; selecting the same index twice changes nothing.
 */
@QuestValueExec(QuestExec.QUEST_EXEC_UPDATE_PARENT_QUEST_REWARD_INDEX)
public final class ExecUpdateParentQuestRewardIndex extends QuestExecHandler {
    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        return quest.getMainQuest().updateRewardIndex(paramStr);
    }
}
