package domain.usecase.entity;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.geometry.Direction;

/**
 * Walking about with nowhere to go: a while each way, and then another one.
 * Whoever bumps into something stops for a moment and goes another way,
 * instead of walking on the spot against it.
 */
final class WanderingUseCase {

    /** How long it goes the same way. */
    static final int WALK_FRAMES = 120;
    /** How long it stands before what it bumped into: it never turns faster than this. */
    static final int STOP_FRAMES = 30;
    // It does not choose a way that is shut before this part of a tile
    private static final int LOOK_AHEAD_DIVISOR = 2;

    private final EntityUseCase walker;
    private final Surroundings game;
    private int frames;

    /**
     * @param walker who walks about
     * @param game   the place where it does
     */
    WanderingUseCase(EntityUseCase walker, Surroundings game) {
        this.walker = walker;
        this.game = game;
    }

    /** From now on it goes the way it faces, for a whole while. */
    void startAgain() {
        frames = 0;
    }

    /**
     * One more frame.
     *
     * @param choose picks one of the ways that are open (all of them when it is shut in), never an empty list
     */
    void step(Function<List<Direction>, Direction> choose) {
        frames++;
        if (frames < (walker.isBlocked() ? STOP_FRAMES : WALK_FRAMES)) {
            return;
        }
        frames = 0;
        List<Direction> open = openWays();
        walker.face(choose.apply(open.isEmpty() ? List.of(Direction.values()) : open));
    }

    private List<Direction> openWays() {
        int ahead = game.dimensions().tileSize() / LOOK_AHEAD_DIVISOR;
        return Stream.of(Direction.values())
                .filter(way -> !walker.isBlocked()
                || way != walker.direction()).filter(way -> !game.collisionChecker().isWallAhead(walker, way, ahead))
                .toList();
    }
}
