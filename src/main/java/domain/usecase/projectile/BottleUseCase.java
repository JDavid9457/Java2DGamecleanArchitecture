package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;

/**
 * An empty bottle the player throws (B key). It does not hurt: it breaks on
 * whoever it hits, monster or person, and leaves them dizzy and still, like a
 * stone does, for five seconds.
 */
public class BottleUseCase extends PouchProjectileUseCase {

    private static final String BOTTLE_IMAGE = "projectile/bottle";
    private static final int SPEED = 6;
    private static final int LIFETIME_FRAMES = 45;
    private static final int DIZZY_FRAMES = 5 * 60;
    private static final int GLASS = 0xB4E6F0; // pale blue

    public BottleUseCase(Surroundings game) {
        super(game, Ammo.BOTTLE);
        name = GameText.BOTTLE;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = 0;
        // It spins as it flies: upright, then on its side
        look().useFramesForAllDirections(Sprite.tile(BOTTLE_IMAGE + "_1"), Sprite.tile(BOTTLE_IMAGE + "_2"));
    }

    @Override
    protected void affectMonster(int monsterIndex) {
        breakOn(game.world().monstersHere()[monsterIndex]);
    }

    @Override
    protected boolean affectsNpcs() {
        return true;
    }

    @Override
    protected void affectNpc(EntityUseCase npc) {
        breakOn(npc);
    }

    private void breakOn(EntityUseCase target) {
        target.makeDizzy(DIZZY_FRAMES);
        events().playSound(SoundId.GLASS);
    }

    @Override
    protected boolean stopsAtWalls() {
        return true;
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(GLASS);
    }
}
