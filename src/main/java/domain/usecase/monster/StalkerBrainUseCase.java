package domain.usecase.monster;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.geometry.Direction;

/**
 * Afraid of the light but hungry: it comes up to the edge of the player's
 * light and walks around them there, and every few seconds it rushes in to
 * bite, then backs off to the edge again. Hurt, it rushes in at once.
 */
public class StalkerBrainUseCase implements MonsterBrain {

    // Rushing in and backing off, in frames
    private static final int RUSH_FRAMES = 90;
    private static final int BACK_OFF_FRAMES = 40;
    // Between two rushes: 2 to 5 seconds
    private static final int LEAST_WAIT_FRAMES = 2 * 60;
    private static final int MORE_WAIT_FRAMES = 3 * 60;
    // Now and then it turns round and walks the other way about the player
    private static final int TURN_ROUND_ONE_IN = 150;

    private final double ringTiles;
    private final double giveUpTiles;
    private final RandomGenerator random;
    private final MonsterBrain idle;
    private int rushLeft;
    private int backOffLeft;
    private int waitLeft;
    private int side = 1;

    /**
     * @param ringTiles   how far from the player it walks around them, &gt; 1
     * @param giveUpTiles beyond this it leaves the player alone and does what idle does
     * @param random      when it rushes and which way it goes round, not null
     * @param idle        what it does while far, not null
     */
    public StalkerBrainUseCase(double ringTiles, double giveUpTiles, RandomGenerator random, MonsterBrain idle) {
        this.ringTiles = ringTiles;
        this.giveUpTiles = giveUpTiles;
        this.random = Objects.requireNonNull(random, "random");
        this.idle = Objects.requireNonNull(idle, "idle");
        this.waitLeft = nextWait();
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        double distance = monsterUseCase.senses().tilesToPlayer();
        if (distance > giveUpTiles) {
            idle.think(monsterUseCase);
        } else if (rushLeft > 0) {
            rush(monsterUseCase);
        } else if (backOffLeft > 0) {
            backOffLeft--;
            monsterUseCase.steps().fleeFromPlayer();
        } else if (distance > ringTiles + 1) {
            monsterUseCase.chasePlayer();
        } else if (--waitLeft <= 0) {
            rushLeft = RUSH_FRAMES;
        } else if (distance < ringTiles - 1) {
            monsterUseCase.steps().fleeFromPlayer();
        } else {
            goRound(monsterUseCase);
        }
    }

    private void rush(MonsterUseCase monsterUseCase) {
        rushLeft--;
        monsterUseCase.chasePlayer();
        if (rushLeft == 0) {
            backOffLeft = BACK_OFF_FRAMES;
            waitLeft = nextWait();
        }
    }

    // Sideways to the player: round and round them
    private void goRound(MonsterUseCase monsterUseCase) {
        if (random.nextInt(TURN_ROUND_ONE_IN) == 0) {
            side = -side;
        }
        monsterUseCase.face(Direction.toward(-monsterUseCase.senses().playerDy() * side, monsterUseCase.senses()
                .playerDx() * side));
    }

    private int nextWait() {
        return LEAST_WAIT_FRAMES + random.nextInt(MORE_WAIT_FRAMES);
    }

    // Hurt, it rushes in at once
    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        rushLeft = RUSH_FRAMES;
        backOffLeft = 0;
    }

    /** @return true while it rushes in to bite */
    public boolean isRushing() {
        return rushLeft > 0;
    }
}
