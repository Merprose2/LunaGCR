package emu.grasscutter.data.server;

import com.github.davidmoten.rtreemulti.RTree;
import com.github.davidmoten.rtreemulti.geometry.Geometry;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.SceneIndexManager;
import java.util.*;

public class Grid {
    public transient RTree<Map.Entry<GridPosition, Set<Integer>>, Geometry> gridOptimized = null;
    /**
     * Answers already worked out, by grid cell and range. A player stands in the same cell for many
     * ticks, and the grid never changes after it is loaded, so the tree is queried once per cell.
     */
    private transient java.util.concurrent.ConcurrentHashMap<NearbyKey, Set<Integer>> nearbyCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    private record NearbyKey(int x, int z, int width, int range) {}

    private static final int NEARBY_CACHE_LIMIT = 20000;

    public Map<GridPosition, Set<Integer>> grid = new LinkedHashMap<>();

    /** Creates an optimized cache of the grid. */
    private void optimize() {
        if (this.gridOptimized == null) {
            var gridValues = new ArrayList<Map.Entry<GridPosition, Set<Integer>>>();
            this.grid.forEach((k, v) -> gridValues.add(new AbstractMap.SimpleEntry<>(k, v)));
            this.gridOptimized =
                    SceneIndexManager.buildIndex(2, gridValues, entry -> entry.getKey().toPoint());
        }
    }

    /**
     * @return The correctly loaded grid map.
     */
    public Map<GridPosition, Set<Integer>> getGrid() {
        return this.grid;
    }

    public Set<Integer> getNearbyGroups(int vision_level, Position position) {
        this.optimize(); // Check to see if the grid is optimized.

        int width = Grasscutter.getConfig().server.game.visionOptions[vision_level].gridWidth;
        int vision_range = Grasscutter.getConfig().server.game.visionOptions[vision_level].visionRange;
        int vision_range_grid = vision_range / width;

        GridPosition pos = new GridPosition(position, width);

        var key = new NearbyKey(pos.getX(), pos.getZ(), width, vision_range_grid);
        var cached = this.nearbyCache.get(key);
        if (cached != null) return cached;

        // Construct a list of nearby groups, adding 1 more cell because a player can be in an edge
        // case; this does not affect loading much.
        var nearby = new HashSet<Integer>(100);
        SceneIndexManager.queryNeighbors(gridOptimized, pos.toDoubleArray(), vision_range_grid + 1)
                .forEach(e -> nearby.addAll(e.getValue()));
        var result = Collections.unmodifiableSet(nearby);
        if (this.nearbyCache.size() >= NEARBY_CACHE_LIMIT) this.nearbyCache.clear();
        this.nearbyCache.put(key, result);
        return result;
    }
}
