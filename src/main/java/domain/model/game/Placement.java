package domain.model.game;

import java.util.Objects;

/**
 * Something that is on a map when a new game starts: what it is and in which
 * tile. The maps' content files are read into these, so adding an enemy or
 * an item to a map does not need any code.
 *
 * @param kind what sort of thing it is, not null
 * @param name which one, as the catalogs know it (AXE, OLD_MAN, GREEN_SLIME...), not blank
 * @param col  tile column, &gt;= 0
 * @param row  tile row, &gt;= 0
 */
public record Placement(Kind kind, String name, int col, int row) {

    /** The sorts of things a map can have. */
    public enum Kind {
        /** An item lying on the map (ItemId). */
        ITEM,
        /** A character to talk to. */
        NPC,
        MONSTER,
        /** A tile that can be broken, like a dry tree. */
        TILE
    }

    /**
     * @throws NullPointerException     if kind or name is null
     * @throws IllegalArgumentException if name is blank, or col or row is negative
     */
    public Placement {
        Objects.requireNonNull(kind, "kind");
        if (Objects.requireNonNull(name, "name").isBlank()) {
            throw new IllegalArgumentException("A placement needs a name");
        }
        if (col < 0 || row < 0) {
            throw new IllegalArgumentException("Tile must not be negative: " + col + ", " + row);
        }
    }
}
