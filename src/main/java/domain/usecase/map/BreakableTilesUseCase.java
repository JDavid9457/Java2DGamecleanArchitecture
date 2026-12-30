package domain.usecase.map;

import java.util.Map;
import java.util.Optional;

import domain.model.game.Material;

/**
 * Which map tiles can be broken with a tool, how many hits they take and
 * what is left. The numbers are the tile numbers of the map files.
 */
public final class BreakableTilesUseCase {

    /** A green tree on grass. */
    public static final int TREE = 41;
    /** What is left of a tree: a stump on grass, walkable. */
    public static final int STUMP = 47;
    /** A rock on grass, and on sand. */
    public static final int ROCK_ON_GRASS = 45;
    public static final int ROCK_ON_SAND = 46;
    private static final int GRASS = 10;
    private static final int SAND = 26;

    /**
     * @param material what it is made of: the tool must work on it, not null
     * @param hits     hits it takes, with a tool of power 1, &gt;= 1
     * @param becomes  tile number it turns into
     * @param stones   small stones it leaves for the player, &gt;= 0
     */
    public record Breakable(Material material, int hits, int becomes, int stones) {
    }

    private static final Map<Integer, Breakable> TABLE = Map.of(
            TREE, new Breakable(Material.WOOD, 4, STUMP, 0),
            ROCK_ON_GRASS, new Breakable(Material.STONE, 3, GRASS, 3),
            ROCK_ON_SAND, new Breakable(Material.STONE, 3, SAND, 3));

    private BreakableTilesUseCase() {
    }

    /** @return how that tile breaks; empty if it cannot be broken */
    public static Optional<Breakable> of(int tileNumber) {
        return Optional.ofNullable(TABLE.get(tileNumber));
    }
}
