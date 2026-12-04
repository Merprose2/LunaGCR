package emu.grasscutter.game.quest.handlers;

import emu.grasscutter.game.quest.QuestGroupSuite;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameQuest;

public abstract class QuestExecHandler {
    /**
     * Whether the quest belongs to a guest in someone else's world. That world follows its owner's
     * quests only; a guest's world changes are recorded and applied in their own world.
     */
    protected static boolean isGuest(GameQuest quest) {
        var world = quest.getOwner().getWorld();
        return world != null && world.getHost() != null && world.getHost() != quest.getOwner();
    }

    protected static void recordGroupSuite(GameQuest quest, int sceneId, int groupId, int suiteId) {
        if (suiteId <= 0) return;
        quest
                .getMainQuest()
                .getQuestGroupSuites()
                .add(QuestGroupSuite.of().scene(sceneId).group(groupId).suite(suiteId).build());
    }

    public abstract boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr);
}
