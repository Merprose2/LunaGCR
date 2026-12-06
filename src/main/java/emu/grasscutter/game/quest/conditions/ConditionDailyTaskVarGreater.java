// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 6c69d056
package emu.grasscutter.game.quest.conditions;

import static emu.grasscutter.game.quest.enums.QuestCond.QUEST_COND_DAILY_TASK_VAR_GT;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.QuestValueCond;

/**
 * [dailyTaskId, varIndex, value]. The 7.0 quest data also has a two parameter form
 * [dailyTaskId, varIndex], which is compared against 0.
 */
@QuestValueCond(QUEST_COND_DAILY_TASK_VAR_GT)
public final class ConditionDailyTaskVarGreater extends BaseCondition {
    @Override
    public boolean execute(
            Player owner,
            QuestData questData,
            QuestData.QuestAcceptCondition condition,
            String paramStr,
            int... params) {
        if (owner == null
                || owner.getDailyTaskManager() == null
                || condition.getParam() == null
                || condition.getParam().length < 2) {
            return false;
        }
        int[] p = condition.getParam();
        int expected = p.length >= 3 ? p[2] : 0;
        return owner.getDailyTaskManager().getDailyTaskVar(p[0], p[1]) > expected;
    }
}
