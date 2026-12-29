package domain.usecase.projectile;

import domain.usecase.entity.Flames;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Surroundings;

/** It sets on fire the place where it ends, like a small molotov. */
public class IncendiaryBullet extends Bullet {

    private static final String IMAGES = "projectile/bullet_fire";
    private static final int SPARKS = 0xFF9A2E;

    /**
     * @param attack    how much it hurts by itself, &gt;= 0
     * @param knockBack how far it pushes, &gt;= 0
     */
    public IncendiaryBullet(Surroundings game, int attack, int knockBack) {
        super(game, attack, knockBack, IMAGES);
    }

    @Override
    public boolean isOnPlayersSide() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (!alive) {
            Flames.at(game, this);
        }
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
