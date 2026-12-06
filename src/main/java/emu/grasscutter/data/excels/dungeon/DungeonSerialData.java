package emu.grasscutter.data.excels.dungeon;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.Getter;

/** Per-boss weekly claim rules of the Trounce (weekly boss) domains: price and claims per week. */
@ResourceType(name = "DungeonSerialConfigData.json")
public class DungeonSerialData extends GameResource {
    @Getter(onMethod_ = @Override)
    private int id;

    @SerializedName("MaxTakeNum")
    @Getter
    private int maxTakeNum;

    @SerializedName("takeCost")
    @Getter
    private int takeCost;
}
