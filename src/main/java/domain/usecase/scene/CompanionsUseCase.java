package domain.usecase.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.object.WorldObjectUseCase;

/** Those who go with the player wherever they go: when the player appears in another place, so do they, beside them. */
public class CompanionsUseCase {

    // How far from the player a free place is looked for
    private static final int FARTHEST_TILES = 4;

    private final Surroundings game;

    /** @param game where they are, not null */
    public CompanionsUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * The player goes to another place, or to another map, and they follow.
     *
     * @param playerMoves what takes the player there, not null
     */
    public void travel(Runnable playerMoves) {
        List<EntityUseCase> coming = leave();
        playerMoves.run();
        for (EntityUseCase companion : coming) {
            standBesidePlayer(companion);
            game.world().addMonster(game.world().currentMap(), companion);
        }
    }

    private List<EntityUseCase> leave() {
        List<EntityUseCase> coming = new ArrayList<>();
        EntityUseCase[] here = game.world().monstersHere();
        for (int i = 0; i < here.length; i++) {
            if (here[i] != null && here[i].followsPlayer()) {
                coming.add(here[i]);
                here[i] = null;
            }
        }
        return coming;
    }

    // The nearest free tile; with none, where the player is
    private void standBesidePlayer(EntityUseCase companion) {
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

    private boolean fits(EntityUseCase companion, int col, int row) {
        Stream<WorldObjectUseCase> solid = Stream.of(
                Stream.of(game.world().objectsHere()).filter(item -> item != null && item.isSolid()),
                Stream.of(game.world().npcsHere()), Stream.of(game.world().monstersHere()),
                Stream.of(game.world().interactiveTilesHere()), Stream.of(game.player()))
                .flatMap(things -> things);
        return !game.tileMap().isSolid(game.world().currentMap(), col, row)
                && solid.noneMatch(thing -> thing != null
                        && thing.solidBoxInWorld().intersects(companion.solidBoxInWorld()));
    }
}
