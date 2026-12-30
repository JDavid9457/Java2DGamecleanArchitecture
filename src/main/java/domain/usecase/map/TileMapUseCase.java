package domain.usecase.map;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.GridSize;

/**
 * The tile numbers of every map, which tile numbers block the way and which
 * ones are water (it blocks too, but the player can swim in it).
 * Each map has its own size (the world is big, a house is small).
 * Pure data: the images of the tiles belong to the presentation layer.
 */
public class TileMapUseCase {

    /** Tile numbers that exist; the tile table of the presentation says which ones are solid. */
    public static final int TILE_KINDS = 200;

    private static final int[][] EMPTY = new int[1][1];

    private final int[][][] tiles;
    private final boolean[] solid;
    private final boolean[] water;

    /**
     * Every map starts as one walkable tile until its layout is set.
     *
     * @param maps      how many maps, &gt;= 1
     * @param tileKinds how many different tile numbers exist, &gt;= 1
     */
    public TileMapUseCase(int maps, int tileKinds) {
        this.tiles = new int[maps][][];
        Arrays.fill(tiles, EMPTY);
        this.solid = new boolean[tileKinds];
        this.water = new boolean[tileKinds];
    }

    /**
     * @param map 0..maps-1
     * @return columns and rows of that map
     */
    public GridSize size(int map) {
        return new GridSize(tiles[map].length, tiles[map][0].length);
    }

    /**
     * @param map    0..maps-1
     * @param layout tile numbers as [column][row]; a rectangle of at least 1x1, not null. It is copied
     * @throws NullPointerException     if layout is null
     * @throws IllegalArgumentException if the layout is empty or its columns are not all the same height
     */
    public void setLayout(int map, int[][] layout) {
        Objects.requireNonNull(layout, "layout");
        if (layout.length == 0 || layout[0].length == 0) {
            throw new IllegalArgumentException("A map needs at least one tile");
        }
        int[][] copy = new int[layout.length][];
        for (int col = 0; col < layout.length; col++) {
            if (layout[col].length != layout[0].length) {
                throw new IllegalArgumentException("Column " + col + " is not " + layout[0].length + " tiles high");
            }
            copy[col] = layout[col].clone();
        }
        tiles[map] = copy;
    }

    public void setSolid(int tileNumber, boolean blocks) {
        solid[tileNumber] = blocks;
    }

    /** Marks a tile number as water (or not): the player can swim through it. */
    public void setWater(int tileNumber, boolean isWater) {
        water[tileNumber] = isWater;
    }

    /** @return true if the tile is water; outside the map there is none */
    public boolean isWater(int map, int col, int row) {
        return contains(map, col, row) && water[tiles[map][col][row]];
    }

    /** @return the tile number at that place; the place must be inside the map */
    public int tileAt(int map, int col, int row) {
        return tiles[map][col][row];
    }

    /** @return true if that map exists and the place is inside it */
    public boolean contains(int map, int col, int row) {
        return map >= 0 && map < tiles.length && col >= 0 && row >= 0
                && col < tiles[map].length && row < tiles[map][0].length;
    }

    /**
     * Changes one tile (a tree cut down, a rock broken).
     *
     * @param number the new tile number, 0..tileKinds-1
     * @throws IllegalArgumentException if the place is outside the map or the number does not exist
     */
    public void setTile(int map, int col, int row, int number) {
        if (!contains(map, col, row) || number < 0 || number >= solid.length) {
            throw new IllegalArgumentException("Cannot put tile " + number + " at map " + map + " (" + col + ", "
                    + row + ")");
        }
        tiles[map][col][row] = number;
    }

    /** @return true if the tile blocks the way; outside the map always blocks */
    public boolean isSolid(int map, int col, int row) {
        if (col < 0 || row < 0 || col >= tiles[map].length || row >= tiles[map][0].length) {
            return true;
        }
        return solid[tiles[map][col][row]];
    }
}
