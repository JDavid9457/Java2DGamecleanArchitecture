package domain.model.game;

import java.util.Objects;

import domain.model.validation.Preconditions;

/**
 * How big things are: one tile in pixels, the visible screen and every map, in tiles.
 *
 * @param tileSize pixels of one tile on screen, &gt;= 1
 * @param screen   tiles visible at once, not null
 * @param world    tiles of every map, not null
 */
public record GameDimensions(int tileSize, GridSize screen, GridSize world) {

    /**
     * @throws IllegalArgumentException if tileSize is below 1
     * @throws NullPointerException     if screen or world is null
     */
    public GameDimensions {
        Preconditions.requirePositive(tileSize, "tileSize");
        Objects.requireNonNull(screen, "screen");
        Objects.requireNonNull(world, "world");
    }

    /** Width of the visible screen, in pixels. */
    public int screenWidth() {
        return tileSize * screen.columns();
    }

    /** Height of the visible screen, in pixels. */
    public int screenHeight() {
        return tileSize * screen.rows();
    }
}
