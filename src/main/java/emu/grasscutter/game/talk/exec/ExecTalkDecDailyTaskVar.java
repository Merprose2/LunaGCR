// Modelled on the quest exec adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 6c69d056
package emu.grasscutter.game.talk.exec;

import emu.grasscutter.data.excels.TalkConfigData;
import emu.grasscutter.data.excels.TalkConfigData.TalkExecParam;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.talk.*;

/** Talk side of the daily task variable execs: [dailyTaskId, varIndex(, delta=1)]. */
@TalkValueExec(TalkExec.TALK_EXEC_DEC_DAILY_TASK_VAR)
public final class ExecTalkDecDailyTaskVar extends TalkExecHandler {
    @Override
    public void execute(Player player, TalkConfigData talkData, TalkExecParam execParam) {
        var p = execParam.getParam();
        var manager = player.getDailyTaskManager();
        if (p == null || p.length < 2 || manager == null) return;
        try {
            manager.decDailyTaskVar(
                    Integer.parseInt(p[0].trim()),
                    Integer.parseInt(p[1].trim()),
                    p.length >= 3 && !p[2].isBlank() ? Integer.parseInt(p[2].trim()) : 1);
        } catch (NumberFormatException ignored) {
            // malformed data: nothing to apply
        }
    }
}
