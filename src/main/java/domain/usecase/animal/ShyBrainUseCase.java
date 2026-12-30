package domain.usecase.animal;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.pathfinding.GridPoint;
import domain.usecase.monster.MonsterUseCase;

/**
 * Grazes: it stands for a while, walks a little, and does not go far from its
 * place. When the player gets close, or hurts it, it runs away until it feels
 * safe. In silent boots they get closer.
 */
public class ShyBrainUseCase implements MonsterBrain {

    /** Once scared it runs for this long at least. */
    public static final int SCARED_FRAMES = 2 * 60;
    /** It does not graze farther than this from its place. */
    public static final int ROAM_TILES = 6;

    private static final int GRAZE_FRAMES = 3 * 60;
    private static final int STROLL_FRAMES = 2 * 60;

    private final double sightTiles;
    private GridPoint place;
    private boolean goingBack;
    private int scared;
    private int frames;

    /**
     * @param sightTiles how close the player has to be to scare it, &gt; 0
     * @param random     so that they do not all move at once, not null
     */
    public ShyBrainUseCase(double sightTiles, RandomGenerator random) {
        if (sightTiles <= 0) {
            throw new IllegalArgumentException("sightTiles must be > 0 but was " + sightTiles);
        }
        this.sightTiles = sightTiles;
        this.frames = Objects.requireNonNull(random, "random").nextInt(GRAZE_FRAMES + STROLL_FRAMES);
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        if (place == null) {
            place = monsterUseCase.senses().ownTile();
        }
        if (monsterUseCase.senses().tilesToPlayer() <= sightTiles * monsterUseCase.senses().preyNoticeability()) {
            scared = Math.max(scared, SCARED_FRAMES);
        }
        if (scared > 0) {
            scared--;
            monsterUseCase.steps().fleeFromPlayer();
        } else {
            graze(monsterUseCase);
        }
    }

    /** @return true while it is running away */
    public boolean isScared() {
        return scared > 0;
    }

    private void graze(MonsterUseCase monsterUseCase) {
        int far = distance(monsterUseCase.senses().ownTile(), place);
        goingBack = far > ROAM_TILES || goingBack && far > 1;
        frames = (frames + 1) % (GRAZE_FRAMES + STROLL_FRAMES);
        if (goingBack) {
            monsterUseCase.steps().walkTo(place);
        } else if (frames < GRAZE_FRAMES) {
            monsterUseCase.holdStill();
        } else {
            monsterUseCase.wander();
        }
    }

    private static int distance(GridPoint from, GridPoint to) {
        return Math.max(Math.abs(from.col() - to.col()), Math.abs(from.row() - to.row()));
    }

    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        scared = 2 * SCARED_FRAMES;
    }
}
