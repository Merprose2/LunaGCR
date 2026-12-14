package emu.grasscutter.data.binout;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.game.world.Position;
import java.util.*;
import lombok.Data;

@Data
public class ScriptSceneData {
    Map<String, ScriptObject> scriptObjectList;

    public Position getDummyPointPosition(int sceneId, String name) {
        if (scriptObjectList == null) return null;
        var points = scriptObjectList.get(sceneId + "/scene" + sceneId + "_dummy_points.lua");
        if (points == null || points.getDummyPoints() == null) return null;
        var position = points.getDummyPoints().get(name + ".pos");
        if (position == null || position.size() < 3) return null;
        var x = position.get(0);
        var y = position.get(1);
        var z = position.get(2);
        if (x == null || y == null || z == null) return null;
        return Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z)
                ? new Position(x, y, z)
                : null;
    }

    @Data
    public static class ScriptObject {
        // private SceneGroup groups;
        @SerializedName("dummy_points")
        private Map<String, List<Float>> dummyPoints;
    }
}
