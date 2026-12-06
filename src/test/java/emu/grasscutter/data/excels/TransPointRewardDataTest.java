package emu.grasscutter.data.excels;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.junit.jupiter.api.Test;

class TransPointRewardDataTest {
    private static final Gson GSON = new Gson();

    private static TransPointRewardData point(int scene, int point, int reward) {
        return GSON.fromJson(
                "{\"sceneId\":" + scene + ",\"pointId\":" + point + ",\"rewardId\":" + reward + "}",
                TransPointRewardData.class);
    }

    private static RewardData reward(String json) {
        var data = GSON.fromJson(json, RewardData.class);
        data.onLoad(); // drops the empty (id 0) filler rows like the resource loader does
        return data;
    }

    @Test
    void waypointAndStatueRewardsComeFromTheExcel() {
        var points = new Int2ObjectOpenHashMap<TransPointRewardData>();
        var rewards = new Int2ObjectOpenHashMap<RewardData>();
        for (var p : new TransPointRewardData[] {point(3, 6, 220310), point(3, 4, 220311)}) {
            points.put(p.getId(), p);
        }
        rewards.put(220310, reward("{\"rewardId\":220310,\"playerExp\":10,\"rewardItemList\":[]}"));
        rewards.put(
                220311,
                reward(
                        "{\"rewardId\":220311,\"playerExp\":50,\"hcoin\":5,\"rewardItemList\":[{\"itemId\":0,\"itemCount\":0}]}"));

        var waypoint = TransPointRewardData.rewardItems(points, rewards, 3, 4);
        assertEquals(2, waypoint.size());
        assertEquals(102, waypoint.get(0).getId());
        assertEquals(50, waypoint.get(0).getCount());
        assertEquals(201, waypoint.get(1).getId());
        assertEquals(5, waypoint.get(1).getCount());

        var exp10 = TransPointRewardData.rewardItems(points, rewards, 3, 6);
        assertEquals(1, exp10.size());
        assertEquals(10, exp10.get(0).getCount());
    }

    @Test
    void unlistedPointOrMissingRewardGivesNothing() {
        var points = new Int2ObjectOpenHashMap<TransPointRewardData>();
        var p = point(3, 9, 999);
        points.put(p.getId(), p);
        var rewards = new Int2ObjectOpenHashMap<RewardData>();
        assertTrue(TransPointRewardData.rewardItems(points, rewards, 3, 9).isEmpty());
        assertTrue(TransPointRewardData.rewardItems(points, rewards, 3, 10).isEmpty());
    }
}
