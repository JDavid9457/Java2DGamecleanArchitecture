package domain.usecase.world;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.GridSize;

/**
 * The tile numbers of every map and which tile numbers block the way.
 * Pure data: the images of the tiles belong to the presentation layer.
 */
public class TileMap {

    private final GridSize size;
    private final int[][][] tiles;
    private final boolean[] solid;

    /**
     * @param size      tiles of every map, not null
     * @param maps      how many maps, &gt;= 1
     * @param tileKinds how many different tile numbers exist, &gt;= 1
     */
    public TileMap(GridSize size, int maps, int tileKinds) {
        this.size = Objects.requireNonNull(size, "size");
        this.tiles = new int[maps][size.columns()][size.rows()];
        this.solid = new boolean[tileKinds];
    }

    public GridSize size() {
        return size;
    }

    /**
     * Replaces the layout of one map.
     *
     * @param map    map index, 0 &lt;= map &lt; maps
     * @param layout tile numbers indexed [column][row], the size of the map, not null
     * @throws IllegalArgumentException if layout does not have the size of the map
     */
    public void setLayout(int map, int[][] layout) {
        if (layout.length != size.columns() || layout[0].length != size.rows()) {
            throw new IllegalArgumentException("Layout is not " + size.columns() + "x" + size.rows());
        }
        for (int col = 0; col < layout.length; col++) {
            tiles[map][col] = Arrays.copyOf(layout[col], layout[col].length);
        }
    }

    /** Says whether a tile number blocks the way. */
    public void setSolid(int tileNumber, boolean blocks) {
        solid[tileNumber] = blocks;
    }

    /** Tile number at (col, row) of a map; the position must be inside the map. */
    public int tileAt(int map, int col, int row) {
        return tiles[map][col][row];
    }

    /** True if (col, row) is outside the map or its tile blocks the way. */
    public boolean isSolid(int map, int col, int row) {
        if (col < 0 || row < 0 || col >= size.columns() || row >= size.rows()) {
            return true;
        }
        return solid[tiles[map][col][row]];
    }
}
