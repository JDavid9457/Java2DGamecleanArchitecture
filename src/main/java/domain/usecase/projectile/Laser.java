package domain.usecase.projectile;

import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** The robots' red beam: fast, it hurts the player and stops at walls and trees. */
public class Laser extends Projectile {

    private static final String LASER_IMAGES = "projectile/laser";
    private static final int SPEED = 10;
    private static final int LIFETIME_FRAMES = 45;
    private static final int ATTACK = 3;
    private static final int SPARKS = 0xFF3C3C; // red

    public Laser(Surroundings game) {
        super(game);
        name = GameText.LASER;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = ATTACK;
        alive = false;
        useWalkSprites(LASER_IMAGES);
    }

    @Override
    protected boolean stopsAtWalls() {
        return true;
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
