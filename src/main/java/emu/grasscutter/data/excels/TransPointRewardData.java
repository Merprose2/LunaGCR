package emu.grasscutter.data.excels;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 08264f5c
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import emu.grasscutter.data.common.ItemParamData;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;

/** First-unlock reward of a scene point (waypoint, statue, ...), keyed by scene and point id. */
@ResourceType(name = "TransPointRewardConfigData.json")
public class TransPointRewardData extends GameResource {
    private int sceneId;
    private int pointId;
    private int rewardId;

    @Override
    public int getId() {
        return key(this.sceneId, this.pointId);
    }

    public int getRewardId() {
        return this.rewardId;
    }

    public static int key(int sceneId, int pointId) {
        return (sceneId << 16) + pointId;
    }

    /**
     * Items granted for first-unlocking the point; empty when the excel defines no reward for it
     * (official behaviour: such points give nothing).
     */
    public static List<ItemParamData> rewardItems(
            Int2ObjectMap<TransPointRewardData> points,
            Int2ObjectMap<RewardData> rewards,
            int sceneId,
            int pointId) {
        var point = points.get(key(sceneId, pointId));
        if (point == null) return List.of();
        var reward = rewards.get(point.getRewardId());
        return reward == null ? List.of() : reward.getAllRewardItems();
    }
}
