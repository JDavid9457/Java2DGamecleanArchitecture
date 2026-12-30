package domain.model.game;

import java.util.Objects;

import domain.model.validation.Preconditions;

/**
 * How big things are: one tile in pixels and the visible screen, in tiles.
 * Each map has its own size (see the TileMapUseCase).
 *
 * @param tileSize pixels of one tile on screen, &gt;= 1
 * @param screen   tiles visible at once, not null
 */
public record GameDimensions(int tileSize, GridSize screen) {

    /**
     * @throws IllegalArgumentException if tileSize is below 1
     * @throws NullPointerException     if screen is null
     */
    public GameDimensions {
        Preconditions.requirePositive(tileSize, "tileSize");
        Objects.requireNonNull(screen, "screen");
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
