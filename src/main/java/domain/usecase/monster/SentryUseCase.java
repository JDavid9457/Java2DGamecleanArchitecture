package domain.usecase.monster;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.gateway.GameEvents;
import domain.model.pathfinding.GridPoint;
import domain.usecase.item.GunUseCase;

import java.util.function.Function;

/** A soldier with a post: with nobody to shoot at, it never strolls far from it. */
public abstract class SentryUseCase extends SoldierUseCase {

    /** How far from its post it strolls before going back, in tiles. */
    public static final int STROLL_TILES = 2;

    private GridPoint post = new GridPoint(0, 0);
    private boolean isGoingBack;

    /** @param game the place, not null */
    protected SentryUseCase(Surroundings game) {
        super(game);
    }

    /**
     * @param game the place, not null
     * @param gun  makes the gun it carries, not null
     */
    protected SentryUseCase(Surroundings game, Function<GameEvents, GunUseCase> gun) {
        super(game, gun);
    }

    /** Put there, that is its post from now on. */
    @Override
    public void moveTo(int x, int y) {
        super.moveTo(x, y);
        int tile = game.dimensions().tileSize();
        post = new GridPoint(Math.max(0, x / tile), Math.max(0, y / tile));
    }

    @Override
    public void wander() {
        double away = tilesToPost();
        isGoingBack = isGoingBack ? away >= 1 : away > STROLL_TILES;
        if (isGoingBack) {
            steps().walkTo(post);
        } else {
            super.wander();
        }
    }

    private double tilesToPost() {
        double tile = game.dimensions().tileSize();
        return Math.hypot(worldX / tile - post.col(), worldY / tile - post.row());
    }
}
