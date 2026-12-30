package domain.usecase.scene;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

import domain.model.game.GameMap;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.gateway.Surroundings;

/** Free places of the world map just out of the sight of the player, for whoever has to appear without being seen. */
class HiddenPlacesUseCase {

    private static final int WORLD = GameMap.WORLD.ordinal();
    // 11 or 12 tiles from the player: out of sight, but close enough to notice them
    private static final int NEAREST_TILES = 11;
    private static final int MORE_TILES = 2;
    private static final int TRIES = 20;

    private final Surroundings game;
    private final RandomGenerator random;

    /**
     * @param game   the game, not null
     * @param random which place it is, not null
     */
    HiddenPlacesUseCase(Surroundings game, RandomGenerator random) {
        this.game = Objects.requireNonNull(game, "game");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Puts someone on a free tile around the player, just off the screen.
     *
     * @param who     not null
     * @param allowed the tiles where they may be, not null
     * @return false if no place was found: they are anywhere
     */
    boolean place(EntityUseCase who, Predicate<GridPoint> allowed) {
        int tile = game.dimensions().tileSize();
        int playerCol = game.player().worldX() / tile;
        int playerRow = game.player().worldY() / tile;
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            int tiles = NEAREST_TILES + random.nextInt(MORE_TILES);
            int col = playerCol + (int) Math.round(Math.cos(angle) * tiles);
            int row = playerRow + (int) Math.round(Math.sin(angle) * tiles);
            who.moveTo(col * tile, row * tile);
            if (isFree(col, row) && allowed.test(new GridPoint(col, row)) && !onScreen(who)) {
                return true;
            }
        }
        return false;
    }

    private boolean isFree(int col, int row) {
        if (!game.tileMap().contains(WORLD, col, row) || game.tileMap().isSolid(WORLD, col, row)) {
            return false;
        }
        int tile = game.dimensions().tileSize();
        for (EntityUseCase breakable : game.world().interactiveTiles[WORLD]) {
            if (breakable != null && breakable.worldX() / tile == col && breakable.worldY() / tile == row) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param who not null
     * @return true if they are on the world map and within the screen, with a tile to spare
     */
    boolean onScreen(EntityUseCase who) {
        return onScreen(who.worldX(), who.worldY());
    }

    /** The same, for a point in world pixels. */
    boolean onScreen(int x, int y) {
        if (game.world().currentMap() != WORLD) {
            return false;
        }
        int tile = game.dimensions().tileSize();
        int halfWidth = (game.dimensions().screen().columns() / 2 + 1) * tile;
        int halfHeight = (game.dimensions().screen().rows() / 2 + 1) * tile;
        return Math.abs(x - game.player().worldX()) <= halfWidth
                && Math.abs(y - game.player().worldY()) <= halfHeight;
    }

    /**
     * @param slots places of a map, not null
     * @return the first one that is free, or -1
     */
    static int freeSlot(EntityUseCase[] slots) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) {
                return i;
            }
        }
        return -1;
    }
}
