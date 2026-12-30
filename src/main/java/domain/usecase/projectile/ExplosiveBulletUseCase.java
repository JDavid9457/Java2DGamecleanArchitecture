package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.usecase.entity.ExplosionUseCase;

/** It blows up where it ends, and hurts everyone around: not to be shot at one's feet. */
public class ExplosiveBulletUseCase extends BulletUseCase {

    private static final String IMAGES = "projectile/bullet_blast";
    private static final int SPARKS = 0xFF4A2E;
    // On top of the strength of the gun
    private static final int CHARGE = 4;

    /**
     * @param attack    strength of the gun: the explosion adds its charge to it, &gt;= 0
     * @param knockBack how far it pushes, &gt;= 0
     */
    public ExplosiveBulletUseCase(Surroundings game, int attack, int knockBack) {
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
            ExplosionUseCase.fellingTrees(game, this, attack + CHARGE);
        }
    }

    // The bullet itself does nothing: the explosion does
    @Override
    protected void affectMonster(int monsterIndex) {
        // It only blows up
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
