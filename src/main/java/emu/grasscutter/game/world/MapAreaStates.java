// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit d25abd34
package emu.grasscutter.game.world;

import com.google.gson.JsonParser;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.utils.FileUtils;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Map area states (Inazuma mist, Sumeru sandstorms, Natlan erosion zones and the like) from
 * MapAreaConfigData. An area is open until a quest changes it with QUEST_EXEC_CHANGE_MAP_AREA_STATE.
 */
public final class MapAreaStates {
    private static volatile List<Integer> ids;

    private MapAreaStates() {}

    /** The configured map area ids, read once from MapAreaConfigData. */
    public static List<Integer> ids() {
        var loaded = ids;
        if (loaded == null) {
            synchronized (MapAreaStates.class) {
                loaded = ids;
                if (loaded == null) ids = loaded = load();
            }
        }
        return loaded;
    }

    /** Every configured area, open unless this player's quests set it otherwise. */
    public static Map<Integer, Boolean> forPlayer(Player player) {
        return forPlayer(player == null ? Map.of() : player.getMapAreaStates(), ids());
    }

    static Map<Integer, Boolean> forPlayer(Map<Integer, Boolean> overrides, List<Integer> configured) {
        var states = new TreeMap<Integer, Boolean>();
        for (int id : configured) states.put(id, overrides.getOrDefault(id, true));
        // A quest may name an area the table does not list; keep what it set.
        overrides.forEach(states::putIfAbsent);
        return states;
    }

    private static List<Integer> load() {
        var out = new ArrayList<Integer>();
        try {
            var path = FileUtils.getExcelPath("MapAreaConfigData.json");
            if (Files.isRegularFile(path)) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    for (var row : JsonParser.parseReader(reader).getAsJsonArray()) {
                        var id = row.getAsJsonObject().get("id");
                        if (id != null) out.add(id.getAsInt());
                    }
                }
            }
        } catch (Exception e) {
            Grasscutter.getLogger().warn("Failed to read MapAreaConfigData", e);
        }
        out.sort(Integer::compare);
        Grasscutter.getLogger().debug("[MapArea] loaded {} map areas", out.size());
        return List.copyOf(out);
    }
}
