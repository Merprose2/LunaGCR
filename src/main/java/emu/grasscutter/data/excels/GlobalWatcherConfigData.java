package emu.grasscutter.data.excels;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
import emu.grasscutter.data.*;
import lombok.Getter;

/** Global watcher definitions; the push tips (tutorial codex) reference these by watcherId. */
@Getter
@ResourceType(name = "GlobalWatcherConfigData.json")
public class GlobalWatcherConfigData extends GameResource {
    private int id;
    private boolean isDisuse;
    private BattlePassMissionData.TriggerConfig triggerConfig;
    private int progress;

    @Override
    public int getId() {
        return this.id;
    }

    public boolean isUsed() {
        return !this.isDisuse;
    }
}
