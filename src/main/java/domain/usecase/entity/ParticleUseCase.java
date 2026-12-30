package domain.usecase.entity;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.geometry.Velocity;

/** A small square that flies out of something that was hit, then falls and disappears. */
public class ParticleUseCase extends EntityUseCase {

    // The particle falls during the last 1/FALLING_FRACTION of its life
    private static final int FALLING_FRACTION = 3;

    private final ParticleStyle style;
    private final int lifetimeFrames;
    private int framesLeft;
    private Velocity velocity;

    /**
     * @param game       the game, not null
     * @param origin   entity the particle comes out of (it starts at its center), not null
     * @param style    look and lifetime, not null
     * @param velocity initial direction and strength of the throw, not null
     * @throws NullPointerException if an argument is null
     */
    public ParticleUseCase(Surroundings game, EntityUseCase origin, ParticleStyle style, Velocity velocity) {
        super(game);
        Objects.requireNonNull(origin, "origin");
        this.style = Objects.requireNonNull(style, "style");
        this.velocity = Objects.requireNonNull(velocity, "velocity");

        speed = style.speed();
        lifetimeFrames = style.maxLife();
        framesLeft = lifetimeFrames;

        int offset = (game.dimensions().tileSize() / 2) - (style.size() / 2);
        worldX = origin.worldX() + offset;
        worldY = origin.worldY() + offset;
    }

    @Override
    public void update() {
        framesLeft--;

        // During the last third of its life the particle starts falling
        if (framesLeft < lifetimeFrames / FALLING_FRACTION) {
            velocity = pulled(velocity);
        }

        worldX += velocity.dx() * speed;
        worldY += velocity.dy() * speed;

        if (framesLeft == 0) {
            alive = false;
        }
    }

    /**
     * @param before how it was moving, not null
     * @return how it moves one frame later, at the end of its life: by default it falls faster and faster
     */
    protected Velocity pulled(Velocity before) {
        return before.withGravity();
    }

    /** Color as 0xRRGGBB. */
    public int getColor() {
        return style.color();
    }

    public int getSize() {
        return style.size();
    }
}
