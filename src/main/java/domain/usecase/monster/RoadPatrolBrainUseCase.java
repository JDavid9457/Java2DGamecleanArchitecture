package domain.usecase.monster;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.model.geometry.Direction;
import domain.model.map.Roads;
import domain.model.pathfinding.GridPoint;
import domain.usecase.monster.gateway.MonsterBrain;

/**
 * Goes up and down the roads of the world: at each crossing it takes one of
 * the others, and only turns back where the road ends. Whatever made it leave
 * the road (a chase, something in its way), it finds its way back to it.
 */
public class RoadPatrolBrainUseCase implements MonsterBrain {

    // Bumping into something for this long, it goes round it, and for how long
    private static final int PATIENCE = 30;
    private static final int GOING_ROUND = 4 * 60;

    private final RandomGenerator random;
    private final LongWalkUseCase walk = new LongWalkUseCase();
    private GridPoint cameFrom;
    private GridPoint goal;
    private int stuck;
    private int goingRound;

    /** @param random which way it takes, not null */
    public RoadPatrolBrainUseCase(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        GridPoint here = monsterUseCase.senses().ownTile();
        if (goal == null) {
            goal = Roads.nearestCrossing(here);
        }
        if (here.equals(goal)) {
            takeAnotherRoad();
        }
        stuck = monsterUseCase.isBlocked() ? stuck + 1 : 0;
        if (stuck > PATIENCE) {
            stuck = 0;
            goingRound = GOING_ROUND;
        }
        goingRound = Math.max(0, goingRound - 1);
        boolean inLine = here.col() == goal.col() || here.row() == goal.row();
        if (goingRound == 0 && inLine) {
            monsterUseCase.face(Direction.toward(goal.col() - here.col(), goal.row() - here.row()));
        } else {
            walk.advance(monsterUseCase, goal::equals);
        }
    }

    private void takeAnotherRoad() {
        List<GridPoint> ways = Roads.from(goal);
        List<GridPoint> others = ways.stream().filter(way -> !way.equals(cameFrom)).toList();
        List<GridPoint> open = others.isEmpty() ? ways : others;
        cameFrom = goal;
        goal = open.get(random.nextInt(open.size()));
    }

    /** It turns to whoever hurt it: that is for the brain that hunts. */
    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        monsterUseCase.runWithThePush();
    }

    /** @return the crossing it is going to; null until it starts */
    GridPoint goal() {
        return goal;
    }
}
