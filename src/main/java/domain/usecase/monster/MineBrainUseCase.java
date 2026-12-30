package domain.usecase.monster;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.tile.OreVeinUseCase;

/**
 * Digs in the mine for the player: it goes to the nearest vein, breaks it and
 * brings them what was in it. It fires at whoever gets in its way; when there
 * are no more veins, or it is badly damaged, it goes back to following them.
 */
public class MineBrainUseCase extends AllyBrainUseCase {

    private static final int SIGHT_TILES = 5;
    private static final int BADLY_DAMAGED = 30;
    private static final int HIT_EVERY = 40;
    // Following the player it stops at 2.5 tiles: from there it hands it over
    private static final double GIVE_TILES = 2.8;

    private final RobotUseCase robotUseCase;
    private final Runnable finished;
    private final Runnable tired;
    private LongWalkUseCase walk = new LongWalkUseCase();
    private OreVeinUseCase vein;
    private int frames;

    /**
     * @param robotUseCase who digs, not null
     * @param finished     there is nothing left to dig, not null
     * @param tired        it is too damaged to go on, not null
     */
    MineBrainUseCase(RobotUseCase robotUseCase, Runnable finished, Runnable tired) {
        this.robotUseCase = Objects.requireNonNull(robotUseCase, "robot");
        this.finished = Objects.requireNonNull(finished, "finished");
        this.tired = Objects.requireNonNull(tired, "tired");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        if (monsterUseCase.lifeAtOrBelow(BADLY_DAMAGED)) {
            tired.run();
            return;
        }
        boolean shooting = monsterUseCase.senses().nearestEnemyOfThePlayer(SIGHT_TILES)
                .filter(enemy -> shootIfInLine(monsterUseCase, enemy)).isPresent();
        if (shooting) {
            return;
        }
        if (robotUseCase.carried().isPresent()) {
            bringItToThePlayer();
        } else {
            dig();
        }
    }

    private void bringItToThePlayer() {
        if (robotUseCase.senses().tilesToPlayer() <= GIVE_TILES) {
            robotUseCase.holdStill();
            robotUseCase.giveToPlayer();
        } else {
            follow(robotUseCase);
        }
    }

    private void dig() {
        if (vein == null || !stands(vein)) {
            walk = new LongWalkUseCase();
            vein = nearestVein().orElse(null);
        }
        if (vein == null) {
            finished.run();
        } else if (isBeside(robotUseCase.senses().tileOf(vein), robotUseCase.senses().ownTile())) {
            hit();
        } else if (!walk.advance(robotUseCase, place -> isBeside(robotUseCase.senses().tileOf(vein), place))) {
            finished.run();
        }
    }

    private void hit() {
        robotUseCase.faceTowards(vein);
        robotUseCase.holdStill();
        frames++;
        if (frames % HIT_EVERY == 0) {
            robotUseCase.hit(vein);
        }
    }

    private Optional<OreVeinUseCase> nearestVein() {
        return veins().min(Comparator.comparingDouble(robotUseCase.senses()::tilesTo));
    }

    private boolean stands(OreVeinUseCase wanted) {
        return veins().anyMatch(standing -> standing == wanted);
    }

    private Stream<OreVeinUseCase> veins() {
        Stream<EntityUseCase> tiles = Stream.of(robotUseCase.surroundings().world().interactiveTilesHere());
        return tiles.filter(OreVeinUseCase.class::isInstance).map(OreVeinUseCase.class::cast);
    }

    private static boolean isBeside(GridPoint rock, GridPoint place) {
        return Math.abs(rock.col() - place.col()) + Math.abs(rock.row() - place.row()) == 1;
    }
}
