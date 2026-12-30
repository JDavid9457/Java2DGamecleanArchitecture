package domain.usecase.monster;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.pathfinding.GridPoint;

/**
 * Someone with hideouts: they run to the one farthest from the player, wait
 * there out of breath, and when the player comes near they leave for another.
 */
public class HideoutBrainUseCase implements MonsterBrain {

    /** The player this close, in tiles, makes them leave. */
    public static final double SCARE_TILES = 5;
    // On the same tile for so long, something is in the way: they go round it, somewhere else
    private static final int STUCK_FRAMES = 20;
    // Long enough to be on another row or column
    private static final int ASIDE_FRAMES = 16;

    private final List<GridPoint> hideouts;
    private GridPoint goal;
    private GridPoint lastTile;
    private int framesOnTile;
    private int framesAside;
    private boolean outOfBreath;

    /**
     * @param hideouts tiles of the map where they hide, at least two
     * @throws NullPointerException     if hideouts is null
     * @throws IllegalArgumentException if there are fewer than two
     */
    public HideoutBrainUseCase(List<GridPoint> hideouts) {
        this.hideouts = List.copyOf(Objects.requireNonNull(hideouts, "hideouts"));
        if (this.hideouts.size() < 2) {
            throw new IllegalArgumentException("there must be another hideout to run to");
        }
    }

    /** @return true once they have reached their first hideout: from then on they run slower */
    public boolean isOutOfBreath() {
        return outOfBreath;
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        GridPoint here = monsterUseCase.senses().ownTile();
        boolean arrived = here.equals(goal);
        outOfBreath |= arrived;
        if (framesAside > 0) {
            framesAside--;
            monsterUseCase.steps().sidestepPlayer();
            return;
        }
        boolean stuck = !arrived && isStuck(here);
        if (goal == null || stuck || arrived && monsterUseCase.senses().tilesToPlayer() < SCARE_TILES) {
            goal = farthestFromPlayer(monsterUseCase);
            framesOnTile = 0;
            framesAside = stuck ? ASIDE_FRAMES : 0;
        }
        monsterUseCase.steps().walkTo(goal);
    }

    private boolean isStuck(GridPoint here) {
        framesOnTile = here.equals(lastTile) ? framesOnTile + 1 : 0;
        lastTile = here;
        return framesOnTile > STUCK_FRAMES;
    }

    // Never the one they are going to, or in: that one is no longer good
    private GridPoint farthestFromPlayer(MonsterUseCase monsterUseCase) {
        GridPoint player = monsterUseCase.senses().tileOf(monsterUseCase.surroundings().player());
        return hideouts.stream().filter(place -> !place.equals(goal))
                .max(Comparator.comparingDouble(place -> tilesBetween(place, player))).orElseThrow();
    }

    private static double tilesBetween(GridPoint one, GridPoint other) {
        return Math.hypot((double) one.col() - other.col(), (double) one.row() - other.row());
    }
}
