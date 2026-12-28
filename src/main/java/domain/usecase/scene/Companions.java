package domain.usecase.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import domain.usecase.entity.Entity;
import domain.usecase.entity.Surroundings;
import domain.usecase.object.WorldObject;
import domain.usecase.world.Refuge;

/** Those who go with the player wherever they go: when the player appears in another place, so do they, beside them. */
public class Companions {

    // How far from the player a free place is looked for
    private static final int FARTHEST_TILES = 4;

    private final Surroundings game;

    /** @param game where they are, not null */
    public Companions(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * The player goes to another place, or to another map, and they follow. If the player is in a refuge, where
     * they do not go in, they wait where they are.
     *
     * @param playerMoves what takes the player there, not null
     */
    public void travel(Runnable playerMoves) {
        if (Refuge.TOWN.sheltersPlayer(game)) {
            playerMoves.run();
            return;
        }
        List<Entity> coming = leave();
        playerMoves.run();
        for (Entity companion : coming) {
            standBesidePlayer(companion);
            game.world().addMonster(game.world().currentMap(), companion);
        }
    }

    private List<Entity> leave() {
        List<Entity> coming = new ArrayList<>();
        Entity[] here = game.world().monstersHere();
        for (int i = 0; i < here.length; i++) {
            if (here[i] != null && here[i].followsPlayer()) {
                coming.add(here[i]);
                here[i] = null;
            }
        }
        return coming;
    }

    // The nearest free tile; with none, where the player is
    private void standBesidePlayer(Entity companion) {
        int tile = game.dimensions().tileSize();
        int col = game.player().worldX() / tile;
        int row = game.player().worldY() / tile;
        for (int far = 1; far <= FARTHEST_TILES; far++) {
            for (int dy = -far; dy <= far; dy++) {
                for (int dx = -far; dx <= far; dx++) {
                    companion.moveTo((col + dx) * tile, (row + dy) * tile);
                    if (fits(companion, col + dx, row + dy)) {
                        return;
                    }
                }
            }
        }
        companion.moveTo(game.player().worldX(), game.player().worldY());
    }

    private boolean fits(Entity companion, int col, int row) {
        Stream<WorldObject> solid = Stream.of(
                Stream.of(game.world().objectsHere()).filter(item -> item != null && item.isSolid()),
                Stream.of(game.world().npcsHere()), Stream.of(game.world().monstersHere()),
                Stream.of(game.world().interactiveTilesHere()), Stream.of(game.player()))
                .flatMap(things -> things);
        return !game.tileMap().isSolid(game.world().currentMap(), col, row)
                && solid.noneMatch(thing -> thing != null
                        && thing.solidBoxInWorld().intersects(companion.solidBoxInWorld()));
    }
}
