package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;

/** Puts in the air what somebody throws or shoots, with a wait between shots. */
class ShotLauncherUseCase {

    /** The wait between shots. */
    static final int COOLDOWN_FRAMES = EntityUseCase.SHOT_COOLDOWN_FRAMES;

    private final EntityUseCase shooter;
    private final Surroundings game;
    private int framesSinceShot;

    /**
     * @param shooter who throws, not null
     * @param game    the place, not null
     */
    ShotLauncherUseCase(EntityUseCase shooter, Surroundings game) {
        this.shooter = shooter;
        this.game = game;
    }

    /** Launches it from where the shooter is, if there is room for it in the air. */
    void launch(ProjectileUseCase thrown) {
        thrown.launchFrom(shooter);
        EntityUseCase[] projectiles = game.world().projectilesHere();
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
