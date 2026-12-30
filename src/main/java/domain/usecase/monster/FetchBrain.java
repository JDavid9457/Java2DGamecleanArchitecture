package domain.usecase.monster;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.TruckPart;
import domain.usecase.vehicle.SpareParts;
import domain.usecase.vehicle.Truck;

/**
 * Looks for the parts of the truck one by one, carries them in its arms and
 * fits them; it fires at whoever gets in its way. When there are none left, or
 * when it is badly damaged, it goes back to the player.
 */
public class FetchBrain extends AllyBrain {

    private static final int SIGHT_TILES = 6;
    private static final int BADLY_DAMAGED = 30;
    // Close enough to the truck to work on it
    private static final int REACH_TILES = 2;

    private final Robot robot;
    private final Runnable finished;
    private final Runnable tired;
    private LongWalk walk = new LongWalk();
    private boolean started;

    /**
     * @param robot    who carries the parts, not null
     * @param finished there is nothing left to bring, not null
     * @param tired    it is too damaged to go on, not null
     */
    FetchBrain(Robot robot, Runnable finished, Runnable tired) {
        this.robot = Objects.requireNonNull(robot, "robot");
        this.finished = Objects.requireNonNull(finished, "finished");
        this.tired = Objects.requireNonNull(tired, "tired");
    }

    @Override
    public void think(Monster monster) {
        Surroundings game = monster.surroundings();
        if (!started) {
            started = true;
            new SpareParts(game).scatter();
        }
        if (monster.lifeAtOrBelow(BADLY_DAMAGED)) {
            tired.run();
            return;
        }
        boolean shooting = monster.senses().nearestEnemyOfThePlayer(SIGHT_TILES)
                .filter(enemy -> shootIfInLine(monster, enemy)).isPresent();
        if (!shooting) {
            Truck.in(game.world()).ifPresentOrElse(truck -> work(game, truck), finished);
        }
    }

    private void work(Surroundings game, Truck truck) {
        if (robot.carried().isPresent()) {
            bringTo(truck);
            return;
        }
        Optional<TruckPart> next = new SpareParts(game).onTheFloor()
                .min(Comparator.comparingDouble(part -> robot.senses().tilesTo(part)));
        next.ifPresentOrElse(this::goFor, finished);
    }

    private void goFor(TruckPart part) {
        GridPoint place = robot.senses().tileOf(part);
        if (robot.senses().ownTile().equals(place)) {
            robot.pickUp(part);
            walk = new LongWalk();
        } else {
            walk.advance(robot, place::equals);
        }
    }

    // The middle of the truck is a tile right and down from its corner
    private void bringTo(Truck truck) {
        GridPoint corner = robot.senses().tileOf(truck);
        boolean there = isNear(corner, robot.senses().ownTile());
        if (there) {
            robot.handOver(truck);
            walk = new LongWalk();
        } else {
            walk.advance(robot, place -> isNear(corner, place));
        }
    }

    private static boolean isNear(GridPoint corner, GridPoint place) {
        return Math.abs(place.col() - corner.col() - 0.5) <= REACH_TILES
                && Math.abs(place.row() - corner.row() - 0.5) <= REACH_TILES;
    }
}
