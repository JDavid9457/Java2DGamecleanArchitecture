package domain.usecase.monster;

import java.util.Objects;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.geometry.Direction;
import domain.model.monster.HunterSenses;

/**
 * Hunts the player, or a robot on their side that is closer: while they are far it behaves like its idle brain; when
 * they come close (or hurt it) it chases them along the shortest path, and it
 * gives up when they get far enough away. While chasing, if the player is in
 * the same row or column, in range and with no wall in between, it turns and
 * throws its projectile at them, then goes on along its way. Badly hurt, it
 * runs from the player instead, until they are far.
 */
public class HunterBrainUseCase implements MonsterBrain {

    private final HunterSenses senses;
    private final MonsterBrain idle;
    private final EyesUseCase eyesUseCase;
    private boolean chasing;

    /**
     * @param senses how far it notices the player and when it gives up, not null
     * @param idle   what it does while not chasing, not null
     * @throws NullPointerException if an argument is null
     */
    public HunterBrainUseCase(HunterSenses senses, MonsterBrain idle) {
        this(senses, idle, EyesUseCase.ALL_ROUND);
    }

    /**
     * @param senses      how far it notices the player and when it gives up, not null
     * @param idle        what it does while not chasing, not null
     * @param eyesUseCase which way it looks for them, not null
     * @throws NullPointerException if an argument is null
     */
    public HunterBrainUseCase(HunterSenses senses, MonsterBrain idle, EyesUseCase eyesUseCase) {
        this.eyesUseCase = Objects.requireNonNull(eyesUseCase, "eyes");
        this.senses = Objects.requireNonNull(senses, "senses");
        this.idle = Objects.requireNonNull(idle, "idle");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        double distance = monsterUseCase.senses().tilesToPrey();
        if (isBadlyHurt(monsterUseCase) && monsterUseCase.senses().tilesToPlayer() <= senses.giveUpTiles()) {
            chasing = false;
            monsterUseCase.steps().fleeFromPlayer();
            return;
        }
        if (distance <= eyesUseCase.reach(monsterUseCase, senses.sightTiles()) && eyesUseCase.notice(monsterUseCase)) {
            chasing = true;
        } else if (distance > senses.giveUpTiles()) {
            chasing = false;
        }

        if (chasing) {
            monsterUseCase.chasePrey();
            aim(monsterUseCase, distance);
        } else {
            idle.think(monsterUseCase);
        }
    }

    private boolean isBadlyHurt(MonsterUseCase monsterUseCase) {
        return senses.fleeAtPercent() > 0 && monsterUseCase.lifeAtOrBelow(senses.fleeAtPercent());
    }

    // A projectile flies straight, so it is only worth throwing at a player lined up with it
    private void aim(MonsterUseCase monsterUseCase, double distance) {
        if (distance <= senses.shootTiles() && monsterUseCase.canShoot() && monsterUseCase.senses().preyInClearLine()) {
            Direction way = monsterUseCase.direction();
            monsterUseCase.facePrey();
            monsterUseCase.shoot();
            monsterUseCase.face(way);
        }
    }

    // Whoever hurts it is found at once, even from afar
    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        chasing = true;
    }

    // It goes to see who is shooting
    @Override
    public void hear(MonsterUseCase monsterUseCase) {
        hurt(monsterUseCase);
    }

    /** @return true while it is after the player */
    public boolean isChasing() {
        return chasing;
    }
}
