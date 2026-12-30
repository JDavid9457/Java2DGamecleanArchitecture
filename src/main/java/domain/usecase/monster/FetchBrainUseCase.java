package domain.usecase.monster;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.pathfinding.GridPoint;
import domain.usecase.item.TruckPartUseCase;
import domain.usecase.vehicle.SparePartsUseCase;
import domain.usecase.vehicle.TruckUseCase;

/**
 * Looks for the parts of the truck one by one, carries them in its arms and
 * fits them; it fires at whoever gets in its way. When there are none left, or
 * when it is badly damaged, it goes back to the player.
 */
public class FetchBrainUseCase extends AllyBrainUseCase {

    private static final int SIGHT_TILES = 6;
    private static final int BADLY_DAMAGED = 30;
    // Close enough to the truck to work on it
    private static final int REACH_TILES = 2;

    private final RobotUseCase robotUseCase;
    private final Runnable finished;
    private final Runnable tired;
    private LongWalkUseCase walk = new LongWalkUseCase();
    private boolean started;

    /**
     * @param robotUseCase who carries the parts, not null
     * @param finished     there is nothing left to bring, not null
     * @param tired        it is too damaged to go on, not null
     */
    FetchBrainUseCase(RobotUseCase robotUseCase, Runnable finished, Runnable tired) {
        this.robotUseCase = Objects.requireNonNull(robotUseCase, "robot");
        this.finished = Objects.requireNonNull(finished, "finished");
        this.tired = Objects.requireNonNull(tired, "tired");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        Surroundings game = monsterUseCase.surroundings();
        if (!started) {
            started = true;
            new SparePartsUseCase(game).scatter();
        }
        if (monsterUseCase.lifeAtOrBelow(BADLY_DAMAGED)) {
            tired.run();
            return;
        }
        boolean shooting = monsterUseCase.senses().nearestEnemyOfThePlayer(SIGHT_TILES)
                .filter(enemy -> shootIfInLine(monsterUseCase, enemy)).isPresent();
        if (!shooting) {
            TruckUseCase.in(game.world()).ifPresentOrElse(truckUseCase -> work(game, truckUseCase), finished);
        }
    }

    private void work(Surroundings game, TruckUseCase truckUseCase) {
        if (robotUseCase.carried().isPresent()) {
            bringTo(truckUseCase);
            return;
        }
        Optional<TruckPartUseCase> next = new SparePartsUseCase(game).onTheFloor()
                .min(Comparator.comparingDouble(part -> robotUseCase.senses().tilesTo(part)));
        next.ifPresentOrElse(this::goFor, finished);
    }

    private void goFor(TruckPartUseCase part) {
        GridPoint place = robotUseCase.senses().tileOf(part);
        if (robotUseCase.senses().ownTile().equals(place)) {
            robotUseCase.pickUp(part);
            walk = new LongWalkUseCase();
        } else {
            walk.advance(robotUseCase, place::equals);
        }
    }

    // The middle of the truck is a tile right and down from its corner
    private void bringTo(TruckUseCase truckUseCase) {
        GridPoint corner = robotUseCase.senses().tileOf(truckUseCase);
        boolean there = isNear(corner, robotUseCase.senses().ownTile());
        if (there) {
            robotUseCase.handOver(truckUseCase);
            walk = new LongWalkUseCase();
        } else {
            walk.advance(robotUseCase, place -> isNear(corner, place));
        }
    }

    private static boolean isNear(GridPoint corner, GridPoint place) {
        return Math.abs(place.col() - corner.col() - 0.5) <= REACH_TILES
                && Math.abs(place.row() - corner.row() - 0.5) <= REACH_TILES;
    }
}
