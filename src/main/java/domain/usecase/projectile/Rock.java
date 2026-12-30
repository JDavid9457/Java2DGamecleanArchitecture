package domain.usecase.projectile;

import domain.model.game.Sprite;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Thrown by the green slimes. */
public class Rock extends Projectile {

    private static final String ROCK_IMAGE = "projectile/rock_down_1";
    private static final int SPEED = 7;
    private static final int LIFETIME_FRAMES = 80;
    private static final int ATTACK = 2;
    private static final int COST = 1;
    private static final int SPARKS = 0x28321E; // dark grey

    public Rock(Surroundings game) {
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
