package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;
import domain.model.text.GameText;
import domain.usecase.entity.ProjectileUseCase;

/**
 * The blue beam of the laser gun: it stops at walls and trees, and overloads machines. A new one is made for each shot.
 */
public class BeamUseCase extends ProjectileUseCase {

    private static final String BEAM_IMAGES = "projectile/beam";
    private static final int SPEED = 14;
    private static final int LIFETIME_FRAMES = 32;
    private static final int SPARKS = 0x3CE0FF; // light blue

    /**
     * @param attack    how much it hurts, &gt;= 0 (the shooter's attack with the gun)
     * @param knockBack how far it pushes, &gt;= 0
     */
    public BeamUseCase(Surroundings game, int attack, int knockBack) {
        super(game);
        name = GameText.LASER;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        this.attack = attack;
        knockBackPower = knockBack;
        look().useWalkSprites(BEAM_IMAGES);
    }

    @Override
    protected Edge edge() {
        return Edge.ENERGY;
    }

    @Override
    protected boolean isShotWithAGun() {
        return true;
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
