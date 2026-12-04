package emu.grasscutter.game.quest.exec;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(QuestExec.QUEST_EXEC_REGISTER_DYNAMIC_GROUP)
public class ExecRegisterDynamicGroup extends QuestExecHandler {

    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        var sceneId = Integer.parseInt(paramStr[0]);
        var groupId = Integer.parseInt(paramStr[1]);

        Grasscutter.getLogger().debug("Registering group {}", groupId);

        var scene = quest.getOwner().getWorld().getSceneById(sceneId);
        if (scene == null) return false;

        if (isGuest(quest)) {
            var group = scene.getScriptManager().findGroup(groupId);
            if (group == null || group.init_config == null) return false;
            recordGroupSuite(quest, sceneId, groupId, group.init_config.suite);
            scene.getGuestQuestGroups().register(quest.getOwner(), groupId);
            return true;
        }
        int suiteId = scene.getGuestQuestGroups().registerForOwner(quest, groupId);
        if (suiteId == -1) return false;

        Grasscutter.getLogger()
                .debug("Registered group {}, suite {} in scene {}", groupId, suiteId, scene.getId());

        return true;
    }
}
