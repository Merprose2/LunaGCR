package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(QuestExec.QUEST_EXEC_REFRESH_GROUP_MONSTER)
public class ExecRefreshGroupMonster extends QuestExecHandler {

    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        var groupId = Integer.parseInt(paramStr[0]);
        var guestGroups = quest.getOwner().getScene().getGuestQuestGroups();
        if (isGuest(quest) && !guestGroups.isFree(quest.getOwner(), groupId)) return true;
        if (!guestGroups.claim(
                quest.getOwner(), "monster:" + groupId + ":" + quest.getSubQuestId())) return true;

        return quest.getOwner().getScene().getScriptManager().refreshGroupMonster(groupId);
    }
}
