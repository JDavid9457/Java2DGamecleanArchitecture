package domain.usecase.entity;

import domain.contracts.Surroundings;

/** Puts in the air what somebody throws or shoots, with a wait between shots. */
class ShotLauncher {

    /** The wait between shots. */
    static final int COOLDOWN_FRAMES = Entity.SHOT_COOLDOWN_FRAMES;

    private final Entity shooter;
    private final Surroundings game;
    private int framesSinceShot;

    /**
     * @param shooter who throws, not null
     * @param game    the place, not null
     */
    ShotLauncher(Entity shooter, Surroundings game) {
        this.shooter = shooter;
        this.game = game;
    }

    /** Launches it from where the shooter is, if there is room for it in the air. */
    void launch(Projectile thrown) {
        thrown.launchFrom(shooter);
        Entity[] projectiles = game.world().projectilesHere();
        for (int i = 0; i < projectiles.length; i++) {
            if (projectiles[i] == null) {
                projectiles[i] = thrown;
                break;
            }
        }
        framesSinceShot = 0;
    }

    /** @return true if enough time has passed since the last shot */
    boolean isReady() {
        return framesSinceShot == COOLDOWN_FRAMES;
    }

    /** One frame went by. */
    void tick() {
        if (framesSinceShot < COOLDOWN_FRAMES) {
            framesSinceShot++;
        }
    }
}
