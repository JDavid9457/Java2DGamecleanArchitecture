package domain.usecase.monster;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Entity;
import domain.usecase.tile.OreVein;

/**
 * Digs in the mine for the player: it goes to the nearest vein, breaks it and
 * brings them what was in it. It fires at whoever gets in its way; when there
 * are no more veins, or it is badly damaged, it goes back to following them.
 */
public class MineBrain extends AllyBrain {

    private static final int SIGHT_TILES = 5;
    private static final int BADLY_DAMAGED = 30;
    private static final int HIT_EVERY = 40;
    // Following the player it stops at 2.5 tiles: from there it hands it over
    private static final double GIVE_TILES = 2.8;

    private final Robot robot;
    private final Runnable finished;
    private final Runnable tired;
    private LongWalk walk = new LongWalk();
    private OreVein vein;
    private int frames;

    /**
     * @param robot    who digs, not null
     * @param finished there is nothing left to dig, not null
     * @param tired    it is too damaged to go on, not null
     */
    MineBrain(Robot robot, Runnable finished, Runnable tired) {
        this.robot = Objects.requireNonNull(robot, "robot");
        this.finished = Objects.requireNonNull(finished, "finished");
        this.tired = Objects.requireNonNull(tired, "tired");
    }

    @Override
    public void think(Monster monster) {
        if (monster.lifeAtOrBelow(BADLY_DAMAGED)) {
            tired.run();
            return;
        }
        boolean shooting = monster.senses().nearestEnemyOfThePlayer(SIGHT_TILES)
                .filter(enemy -> shootIfInLine(monster, enemy)).isPresent();
        if (shooting) {
            return;
        }
        if (robot.carried().isPresent()) {
            bringItToThePlayer();
        } else {
            dig();
        }
    }

    private void bringItToThePlayer() {
        if (robot.senses().tilesToPlayer() <= GIVE_TILES) {
            robot.holdStill();
            robot.giveToPlayer();
        } else {
            follow(robot);
        }
    }

    private void dig() {
        if (vein == null || !stands(vein)) {
            walk = new LongWalk();
            vein = nearestVein().orElse(null);
        }
        if (vein == null) {
            finished.run();
        } else if (isBeside(robot.senses().tileOf(vein), robot.senses().ownTile())) {
            hit();
        } else if (!walk.advance(robot, place -> isBeside(robot.senses().tileOf(vein), place))) {
            finished.run();
        }
    }

    private void hit() {
        robot.faceTowards(vein);
        robot.holdStill();
        frames++;
        if (frames % HIT_EVERY == 0) {
            robot.hit(vein);
        }
    }

    private Optional<OreVein> nearestVein() {
        return veins().min(Comparator.comparingDouble(robot.senses()::tilesTo));
    }

    private boolean stands(OreVein wanted) {
        return veins().anyMatch(standing -> standing == wanted);
    }

    private Stream<OreVein> veins() {
        Stream<Entity> tiles = Stream.of(robot.surroundings().world().interactiveTilesHere());
        return tiles.filter(OreVein.class::isInstance).map(OreVein.class::cast);
    }

    private static boolean isBeside(GridPoint rock, GridPoint place) {
        return Math.abs(rock.col() - place.col()) + Math.abs(rock.row() - place.row()) == 1;
    }
}
