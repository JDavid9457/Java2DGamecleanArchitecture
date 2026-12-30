package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;

/** It gives an electric shock: people stop for a few seconds, and machines blow up when they break. */
public class ShockBulletUseCase extends BulletUseCase {

    private static final String IMAGES = "projectile/bullet_shock";
    private static final int SPARKS = 0x3CE0FF;
    private static final int STUN_FRAMES = 3 * 60;

    /**
     * @param attack    how much it hurts, &gt;= 0
     * @param knockBack how far it pushes, &gt;= 0
     */
    public ShockBulletUseCase(Surroundings game, int attack, int knockBack) {
        super(game, attack, knockBack, IMAGES);
    }

    @Override
    protected Edge edge() {
        return Edge.ENERGY;
    }

    @Override
    protected void affectMonster(int monsterIndex) {
        super.affectMonster(monsterIndex);
        game.world().monstersHere()[monsterIndex].stun(STUN_FRAMES);
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
