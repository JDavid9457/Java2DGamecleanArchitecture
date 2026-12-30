package domain.usecase.monster;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.contracts.MonsterBrain;
import domain.model.geometry.Direction;

/**
 * Afraid of the light but hungry: it comes up to the edge of the player's
 * light and walks around them there, and every few seconds it rushes in to
 * bite, then backs off to the edge again. Hurt, it rushes in at once.
 */
public class StalkerBrain implements MonsterBrain {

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
    public StalkerBrain(double ringTiles, double giveUpTiles, RandomGenerator random, MonsterBrain idle) {
        this.ringTiles = ringTiles;
        this.giveUpTiles = giveUpTiles;
        this.random = Objects.requireNonNull(random, "random");
        this.idle = Objects.requireNonNull(idle, "idle");
        this.waitLeft = nextWait();
    }

    @Override
    public void think(Monster monster) {
        double distance = monster.senses().tilesToPlayer();
        if (distance > giveUpTiles) {
            idle.think(monster);
        } else if (rushLeft > 0) {
            rush(monster);
        } else if (backOffLeft > 0) {
            backOffLeft--;
            monster.steps().fleeFromPlayer();
        } else if (distance > ringTiles + 1) {
            monster.chasePlayer();
        } else if (--waitLeft <= 0) {
            rushLeft = RUSH_FRAMES;
        } else if (distance < ringTiles - 1) {
            monster.steps().fleeFromPlayer();
        } else {
            goRound(monster);
        }
    }

    private void rush(Monster monster) {
        rushLeft--;
        monster.chasePlayer();
        if (rushLeft == 0) {
            backOffLeft = BACK_OFF_FRAMES;
            waitLeft = nextWait();
        }
    }

    // Sideways to the player: round and round them
    private void goRound(Monster monster) {
        if (random.nextInt(TURN_ROUND_ONE_IN) == 0) {
            side = -side;
        }
        monster.face(Direction.toward(-monster.senses().playerDy() * side, monster.senses().playerDx() * side));
    }

    private int nextWait() {
        return LEAST_WAIT_FRAMES + random.nextInt(MORE_WAIT_FRAMES);
    }

    // Hurt, it rushes in at once
    @Override
    public void hurt(Monster monster) {
        rushLeft = RUSH_FRAMES;
        backOffLeft = 0;
    }

    /** @return true while it rushes in to bite */
    public boolean isRushing() {
        return rushLeft > 0;
    }
}
