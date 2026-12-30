package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.Sprite;
import domain.model.text.GameText;
import domain.usecase.entity.ProjectileUseCase;

/** Thrown by the green slimes. */
public class RockUseCase extends ProjectileUseCase {

    private static final String ROCK_IMAGE = "projectile/rock_down_1";
    private static final int SPEED = 7;
    private static final int LIFETIME_FRAMES = 80;
    private static final int ATTACK = 2;
    private static final int COST = 1;
    private static final int SPARKS = 0x28321E; // dark grey

    public RockUseCase(Surroundings game) {
        super(game);
        name = GameText.ROCK;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = ATTACK;
        useCost = COST;
        alive = false;
        // A rock looks the same whatever the direction
        Sprite image = Sprite.tile(ROCK_IMAGE);
        look().useFramesForAllDirections(image, image);
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
