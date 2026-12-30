package domain.usecase.projectile;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;
import domain.model.text.GameText;
import domain.usecase.entity.ProjectileUseCase;

/** The robots' red beam: fast, and it stops at walls and trees. */
public class LaserUseCase extends ProjectileUseCase {

    private static final String LASER_IMAGES = "projectile/laser";
    private static final int SPEED = 10;
    private static final int LIFETIME_FRAMES = 45;
    private static final int ATTACK = 3;
    private static final int SPARKS = 0xFF3C3C; // red

    private final Edge edge;

    /** The beam of a robot on watch. */
    public LaserUseCase(Surroundings game) {
        this(game, ATTACK, Edge.BLUNT);
    }

    /**
     * @param game   where it flies, not null
     * @param attack how strong it is, &gt;= 0
     * @param edge   how well it tears off each part of a body, not null
     */
    public LaserUseCase(Surroundings game, int attack, Edge edge) {
        super(game);
        this.edge = Objects.requireNonNull(edge, "edge");
        name = GameText.LASER;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        this.attack = attack;
        alive = false;
        look().useWalkSprites(LASER_IMAGES);
    }

    @Override
    protected Edge edge() {
        return edge;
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
