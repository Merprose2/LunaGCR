package emu.grasscutter.data.excels.leyline;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** One difficulty level of a Stygian Onslaught schedule (LeyLineLevelExcelConfigData). */
@ResourceType(name = "LeyLineLevelExcelConfigData.json")
@Getter
public class LeyLineLevelData extends GameResource {
    private int id;
    /** 1..6 */
    private int MMKEJFCFMBN;
    /** Monster level minus one. */
    private int reviseLevel;
    /** Battle time limit in seconds (0 = default). */
    private List<Integer> PFCPNCCOAPB;
    private List<Integer> watcherList;
    /** One boss level config per round. */
    private List<Integer> levelConfigList;

    public int getDifficulty() {
        return this.MMKEJFCFMBN;
    }

    public int getTimeLimitSeconds() {
        return this.PFCPNCCOAPB == null || this.PFCPNCCOAPB.isEmpty() ? 0 : this.PFCPNCCOAPB.get(0);
    }
}
