package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;
import domain.model.text.GameText;
import domain.usecase.entity.ProjectileUseCase;

/**
 * A bullet from the pistol or the machine gun: very fast, it hurts the first
 * monster it hits and stops at walls and trees. A new one is made for each shot.
 */
public class BulletUseCase extends ProjectileUseCase {

    private static final String BULLET_IMAGES = "projectile/bullet";
    private static final int SPEED = 16;
    private static final int LIFETIME_FRAMES = 28;
    private static final int SPARKS = 0xFFD25A; // yellow

    /**
     * @param attack    how much it hurts, &gt;= 0 (the shooter's attack with the gun)
     * @param knockBack how far it pushes, &gt;= 0
     */
    public BulletUseCase(Surroundings game, int attack, int knockBack) {
        this(game, attack, knockBack, BULLET_IMAGES);
    }

    /** @param images its own look: the special bullets have another colour */
    protected BulletUseCase(Surroundings game, int attack, int knockBack, String images) {
        super(game);
        name = GameText.BULLET;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        this.attack = attack;
        knockBackPower = knockBack;
        look().useWalkSprites(images);
    }

    @Override
    protected Edge edge() {
        return Edge.CUTTING;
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
