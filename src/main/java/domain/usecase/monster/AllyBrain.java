package domain.usecase.monster;

import java.util.Optional;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Entity;

/** Base of what a robot does on the player's side: how it fights and how it follows them. */
public abstract class AllyBrain implements MonsterBrain {

    private static final double NEAR_TILES = 2.5;
    // From farther than this it needs a longer look for the way back
    private static final double FAR_TILES = 10;
    // Its laser does not fly much farther
    private static final double RANGE_TILES = 8;
    // So close they are almost touching: it cannot miss, even if they stand diagonally and block each other
    private static final double POINT_BLANK_TILES = 0.9;

    private LongWalk wayBack = new LongWalk();

    /**
     * Goes for the nearest enemy of the player: it lines up with it and shoots.
     *
     * @param ally  who fights, not null
     * @param tiles how far it looks for one, &gt; 0
     * @return false if there is nobody to fight that close, or it has nothing to fight with
     */
    protected static boolean fight(Monster ally, double tiles) {
        Optional<Entity> enemy = ally.isArmed() ? ally.nearestEnemyOfThePlayer(tiles) : Optional.empty();
        if (enemy.isEmpty()) {
            return false;
        }
        if (!shootIfInLine(ally, enemy.get())) {
            ally.chase(enemy.get());
        }
        return true;
    }

    /**
     * @param ally  who shoots, not null
     * @param enemy who at, not null
     * @return true if it was in line and in range (or almost touching), so it stopped to shoot
     */
    protected static boolean shootIfInLine(Monster ally, Entity enemy) {
        double tiles = ally.tilesTo(enemy);
        if (tiles > POINT_BLANK_TILES && (tiles > RANGE_TILES || !ally.inClearLine(enemy))) {
            return false;
        }
        ally.faceTowards(enemy);
        ally.holdStill();
        ally.shoot();
        return true;
    }

    /** Stays close to the player, or comes back to them from wherever it is; it waits for them outside a refuge. */
    protected void follow(Monster ally) {
        if (ally.isPlayerSheltered()) {
            ally.holdStill();
            return;
        }
        GridPoint player = ally.tileOf(ally.surroundings().player());
        if (ally.tilesToPlayer() <= FAR_TILES) {
            // The next time it is far, the player will be somewhere else: that way is forgotten
            wayBack = new LongWalk();
            ally.accompanyPlayer(NEAR_TILES);
        } else if (!wayBack.advance(ally, player::equals)) {
            ally.accompanyPlayer(NEAR_TILES);
        }
    }
}
