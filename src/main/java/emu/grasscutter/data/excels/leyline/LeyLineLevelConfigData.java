package emu.grasscutter.data.excels.leyline;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.Getter;

/** Boss descriptor of a Stygian Onslaught round (LeyLineLevelConfigExcelConfigData). */
@ResourceType(name = "LeyLineLevelConfigExcelConfigData.json")
@Getter
public class LeyLineLevelConfigData extends GameResource {
    private int id;
    private String specialMonsterIcon;
}
