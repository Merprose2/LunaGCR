package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import lombok.val;

@QuestValueExec(QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE)
public class ExecRefreshGroupSuite extends QuestExecHandler {

    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        val sceneId = Integer.parseInt(paramStr[0]);
        val entries = paramStr[1].split(";");
        val scene = quest.getOwner().getWorld().getSceneById(sceneId);
        val scriptManager = scene.getScriptManager();
        val guestGroups = scene.getGuestQuestGroups();

        boolean result = true;
        for (var entry : entries) {
            val entryArray = entry.split(",");
            val groupId = Integer.parseInt(entryArray[0]);
            val suiteId = Integer.parseInt(entryArray[1]);
            val claimed =
                    guestGroups.claim(
                            quest.getOwner(), "suite:" + groupId + ":" + suiteId + ":" + quest.getSubQuestId());
            if (isGuest(quest)) {
                recordGroupSuite(quest, sceneId, groupId, suiteId);
                if (claimed) guestGroups.show(quest.getOwner(), groupId, suiteId);
                continue;
            }
            if (!claimed && scriptManager.getGroupInstanceById(groupId) != null
                    && scriptManager.getGroupInstanceById(groupId).getActiveSuiteId() == suiteId) {
                // A guest on the same step was faster.
                recordGroupSuite(quest, sceneId, groupId, suiteId);
                guestGroups.takeOver(groupId);
                continue;
            }

            if (!scriptManager.refreshGroupSuite(groupId, suiteId, quest)) {
                result = false;
            }
            guestGroups.takeOver(groupId);
            scriptManager.getGroupById(groupId).dontUnload = true;
        }

        return result;
    }
}
