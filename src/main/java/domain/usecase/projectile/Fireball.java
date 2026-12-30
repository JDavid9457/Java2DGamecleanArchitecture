package domain.usecase.projectile;

import domain.usecase.entity.Entity;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** The player's spell (F key). Costs mana. */
public class Fireball extends Projectile {

    private static final String FIREBALL_SPRITES = "projectile/fireball";
    private static final int SPEED = 5;
    private static final int LIFETIME_FRAMES = 80;
    private static final int ATTACK = 2;
    private static final int MANA_COST = 1;
    private static final int SPARKS = 0xF03200; // red

    public Fireball(Surroundings game) {
        super(game);
        name = GameText.FIREBALL;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = ATTACK;
        useCost = MANA_COST;
        alive = false;
        look().useWalkSprites(FIREBALL_SPRITES);
    }

    @Override
    public boolean haveResource(Entity user) {
        return user.mana().hasAtLeast(useCost);
    }

    @Override
    public void subtractResource(Entity user) {
        user.mana().drain(useCost);
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
