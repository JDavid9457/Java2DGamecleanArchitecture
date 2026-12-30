package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;
import domain.model.text.gateway.PhraseRepository;
import domain.usecase.entity.ProjectileUseCase;

import java.util.Objects;

/** A blow of the claws or the forks of a robot: it reaches a tile and a half, and nothing further. */
public class ClawUseCase extends ProjectileUseCase {

    private static final String IMAGES = "projectile/claw";
    private static final int SPEED = 6;
    private static final int LIFETIME_FRAMES = 10;
    private static final int PUSH = 6;
    private static final int SPARKS = 0xFFD84A; // yellow

    /**
     * @param game   where it hits, not null
     * @param whose  what the robot is called, not null
     * @param attack how strong it is, &gt;= 0
     */
    public ClawUseCase(Surroundings game, PhraseRepository whose, int attack) {
        super(game);
        name = Objects.requireNonNull(whose, "whose");
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        this.attack = attack;
        knockBackPower = PUSH;
        alive = false;
        look().useWalkSprites(IMAGES);
    }

    @Override
    protected Edge edge() {
        return Edge.CUTTING;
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
