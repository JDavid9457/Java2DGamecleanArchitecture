package domain.model.exploration;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import domain.model.pathfinding.GridPoint;
import domain.model.validation.Preconditions;

/** Which tiles of each map have been seen, by the player or by a robot sent to explore. */
public class ExploredMap {

    /** Columns and rows of the biggest map it can remember. */
    public static final int MAX_SIDE = 256;

    private final Map<Integer, BitSet> seen = new HashMap<>();

    /**
     * Everything around a tile is seen.
     *
     * @param map    number of the map, &gt;= 0
     * @param center not null; it may be outside the map
     * @param radius in tiles, &gt;= 0
     */
    public void reveal(int map, GridPoint center, int radius) {
        Objects.requireNonNull(center, "center");
        Preconditions.requireNonNegative(radius, "radius");
        BitSet tiles = seen.computeIfAbsent(map, any -> new BitSet());
        for (int row = Math.max(0, center.row() - radius); row <= Math.min(MAX_SIDE - 1, center.row() + radius); row++) {
            int dy = row - center.row();
            int half = (int) Math.sqrt((double) radius * radius - dy * dy);
            int first = Math.max(0, center.col() - half);
            int last = Math.min(MAX_SIDE - 1, center.col() + half);
            if (first <= last) {
                tiles.set(index(first, row), index(last, row) + 1);
            }
        }
    }

    /** @return true if that tile has been seen */
    public boolean isExplored(int map, int col, int row) {
        boolean inside = col >= 0 && row >= 0 && col < MAX_SIDE && row < MAX_SIDE;
        return inside && seen.containsKey(map) && seen.get(map).get(index(col, row));
    }

    /**
     * @param map    number of the map, &gt;= 0
     * @param width  columns of the map, &gt;= 0
     * @param height rows of the map, &gt;= 0
     * @return how many tiles inside that rectangle have been seen
     */
    public int exploredCount(int map, int width, int height) {
        Preconditions.requireNonNegative(width, "width");
        Preconditions.requireNonNegative(height, "height");
        BitSet tiles = seen.get(map);
        if (tiles == null || width == 0 || height == 0) {
            return 0;
        }
        int maxCol = Math.min(width, MAX_SIDE);
        int maxRow = Math.min(height, MAX_SIDE);
        int count = 0;
        for (int row = 0; row < maxRow; row++) {
            int start = index(0, row);
            int end = start + maxCol;
            for (int bit = tiles.nextSetBit(start); bit >= 0 && bit < end; bit = tiles.nextSetBit(bit + 1)) {
                count++;
            }
        }
        return count;
    }

    /** Nothing has been seen yet: a new game. */
    public void clear() {
        seen.clear();
    }

    /** @return a copy of what has been seen of a map, one bit for each tile, to be saved */
    public byte[] toBytes(int map) {
        return seen.getOrDefault(map, new BitSet()).toByteArray();
    }

    /**
     * What had been seen of a map when it was saved.
     *
     * @param map   number of the map, &gt;= 0
     * @param bytes as given by {@link #toBytes(int)}, not null
     */
    public void restore(int map, byte[] bytes) {
        seen.put(map, BitSet.valueOf(bytes));
    }

    private static int index(int col, int row) {
        return row * MAX_SIDE + col;
    }
}
