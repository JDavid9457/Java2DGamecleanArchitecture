package domain.usecase.projectile;

import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Surroundings;

/** It opens inside whatever it hits: twice the damage. */
public class HollowPointBullet extends Bullet {

    private static final String IMAGES = "projectile/bullet_hollow";
    private static final int SPARKS = 0xD8E0E8;
    private static final int TIMES_STRONGER = 2;

    /**
     * @param attack    how much a common bullet would hurt, &gt;= 0
     * @param knockBack how far it pushes, &gt;= 0
     */
    public HollowPointBullet(Surroundings game, int attack, int knockBack) {
        super(game, attack * TIMES_STRONGER, knockBack, IMAGES);
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
