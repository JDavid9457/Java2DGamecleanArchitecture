package domain.usecase.monster;

import java.util.List;
import java.util.function.Predicate;

import domain.model.pathfinding.GridPoint;

/** Walks to a place however far it is, stretch by stretch: the usual search for a path only sees places nearby. */
class LongWalkUseCase {

    // Tiles of each stretch, and frames after which it thinks again if it has not got there
    private static final int STRETCH = 6;
    private static final int PATIENCE = 4 * 60;
    // With no way to go, it looks again after this long
    private static final int WAIT = 60;

    private GridPoint stop;
    private int framesLeft;

    /**
     * One more frame of the walk.
     *
     * @param walker not null
     * @param goal   where it wants to go: the nearest tile it is true for, not null
     * @return false if it cannot get to any: it stands still
     */
    boolean advance(MonsterUseCase walker, Predicate<GridPoint> goal) {
        framesLeft--;
        if (framesLeft <= 0 || walker.senses().ownTile().equals(stop)) {
            List<GridPoint> way = walker.surroundings().pathFinder().wayToNearest(walker.senses().ownTile(), goal,
                    walker.tilesItAvoids());
            stop = way.isEmpty() ? null : way.get(Math.min(STRETCH, way.size()) - 1);
            framesLeft = stop == null ? WAIT : PATIENCE;
        }
        if (stop == null) {
            walker.holdStill();
            return false;
        }
        walker.steps().walkTo(stop);
        return true;
    }
}
