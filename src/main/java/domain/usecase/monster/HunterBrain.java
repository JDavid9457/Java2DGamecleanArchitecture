package domain.usecase.monster;

import java.util.Objects;

import domain.contracts.MonsterBrain;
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
public class HunterBrain implements MonsterBrain {

    private final HunterSenses senses;
    private final MonsterBrain idle;
    private final Eyes eyes;
    private boolean chasing;

    /**
     * @param senses how far it notices the player and when it gives up, not null
     * @param idle   what it does while not chasing, not null
     * @throws NullPointerException if an argument is null
     */
    public HunterBrain(HunterSenses senses, MonsterBrain idle) {
        this(senses, idle, Eyes.ALL_ROUND);
    }

    /**
     * @param senses how far it notices the player and when it gives up, not null
     * @param idle   what it does while not chasing, not null
     * @param eyes   which way it looks for them, not null
     * @throws NullPointerException if an argument is null
     */
    public HunterBrain(HunterSenses senses, MonsterBrain idle, Eyes eyes) {
        this.eyes = Objects.requireNonNull(eyes, "eyes");
        this.senses = Objects.requireNonNull(senses, "senses");
        this.idle = Objects.requireNonNull(idle, "idle");
    }

    @Override
    public void think(Monster monster) {
        double distance = monster.senses().tilesToPrey();
        if (isBadlyHurt(monster) && monster.senses().tilesToPlayer() <= senses.giveUpTiles()) {
            chasing = false;
            monster.steps().fleeFromPlayer();
            return;
        }
        if (distance <= eyes.reach(monster, senses.sightTiles()) && eyes.notice(monster)) {
            chasing = true;
        } else if (distance > senses.giveUpTiles()) {
            chasing = false;
        }

        if (chasing) {
            monster.chasePrey();
            aim(monster, distance);
        } else {
            idle.think(monster);
        }
    }

    private boolean isBadlyHurt(Monster monster) {
        return senses.fleeAtPercent() > 0 && monster.lifeAtOrBelow(senses.fleeAtPercent());
    }

    // A projectile flies straight, so it is only worth throwing at a player lined up with it
    private void aim(Monster monster, double distance) {
        if (distance <= senses.shootTiles() && monster.canShoot() && monster.senses().preyInClearLine()) {
            Direction way = monster.direction();
            monster.facePrey();
            monster.shoot();
            monster.face(way);
        }
    }

    // Whoever hurts it is found at once, even from afar
    @Override
    public void hurt(Monster monster) {
        chasing = true;
    }

    // It goes to see who is shooting
    @Override
    public void hear(Monster monster) {
        hurt(monster);
    }

    /** @return true while it is after the player */
    public boolean isChasing() {
        return chasing;
    }
}
