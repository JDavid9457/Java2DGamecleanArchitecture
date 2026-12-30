package domain.usecase.monster;

import java.util.Optional;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;

/** Base of what a robot does on the player's side: how it fights and how it follows them. */
public abstract class AllyBrainUseCase implements MonsterBrain {

    private static final double NEAR_TILES = 2.5;
    // From farther than this it needs a longer look for the way back
    private static final double FAR_TILES = 10;
    // So close they are almost touching: it cannot miss, even if they stand diagonally and block each other
    private static final double POINT_BLANK_TILES = 0.9;

    private LongWalkUseCase wayBack = new LongWalkUseCase();

    /**
     * Goes for the nearest enemy of the player: it lines up with it and shoots.
     *
     * @param ally  who fights, not null
     * @param tiles how far it looks for one, &gt; 0
     * @return false if there is nobody to fight that close, or it has nothing to fight with
     */
    protected static boolean fight(MonsterUseCase ally, double tiles) {
        Optional<EntityUseCase> enemy = ally.isArmed() ? ally.senses().nearestEnemyOfThePlayer(tiles) : Optional
                .empty();
        if (enemy.isEmpty()) {
            return false;
        }
        if (!shootIfInLine(ally, enemy.get())) {
            ally.steps().chase(enemy.get());
        }
        return true;
    }

    /**
     * @param ally  who shoots, not null
     * @param enemy who at, not null
     * @return true if it was in line and in range (or almost touching), so it stopped to shoot
     */
    protected static boolean shootIfInLine(MonsterUseCase ally, EntityUseCase enemy) {
        double tiles = ally.senses().tilesTo(enemy);
        if (tiles > POINT_BLANK_TILES && (tiles > ally.reachTiles() || !ally.senses().inClearLine(enemy))) {
            return false;
        }
        ally.faceTowards(enemy);
        ally.holdStill();
        ally.shoot();
        return true;
    }

    /** Stays close to the player, or comes back to them from wherever it is. */
    protected void follow(MonsterUseCase ally) {
        GridPoint player = ally.senses().tileOf(ally.surroundings().player());
        if (ally.senses().tilesToPlayer() <= FAR_TILES) {
            // The next time it is far, the player will be somewhere else: that way is forgotten
            wayBack = new LongWalkUseCase();
            ally.steps().accompanyPlayer(NEAR_TILES);
        } else if (!wayBack.advance(ally, player::equals)) {
            ally.steps().accompanyPlayer(NEAR_TILES);
        }
    }
}
