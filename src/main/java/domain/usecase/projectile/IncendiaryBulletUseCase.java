package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.usecase.entity.FlamesUseCase;

/** It sets on fire the place where it ends, like a small molotov. */
public class IncendiaryBulletUseCase extends BulletUseCase {

    private static final String IMAGES = "projectile/bullet_fire";
    private static final int SPARKS = 0xFF9A2E;

    /**
     * @param attack    how much it hurts by itself, &gt;= 0
     * @param knockBack how far it pushes, &gt;= 0
     */
    public IncendiaryBulletUseCase(Surroundings game, int attack, int knockBack) {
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
            FlamesUseCase.at(game, this);
        }
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
