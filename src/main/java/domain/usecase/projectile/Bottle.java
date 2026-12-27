package domain.usecase.projectile;

import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Entity;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Player;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/**
 * An empty bottle the player throws (B key). It does not hurt: it breaks on
 * whoever it hits, monster or person, and leaves them dizzy and still, like a
 * stone does, for five seconds.
 */
public class Bottle extends Projectile {

    private static final String BOTTLE_IMAGE = "projectile/bottle";
    private static final int SPEED = 6;
    private static final int LIFETIME_FRAMES = 45;
    private static final int COST = 1;
    private static final int DIZZY_FRAMES = 5 * 60;
    private static final int GLASS = 0xB4E6F0; // pale blue

    public Bottle(Surroundings game) {
        super(game);
        name = GameText.BOTTLE;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = 0;
        useCost = COST;
        alive = false;
        // It spins as it flies: upright, then on its side
        useFramesForAllDirections(Sprite.tile(BOTTLE_IMAGE + "_1"), Sprite.tile(BOTTLE_IMAGE + "_2"));
    }

    @Override
    public boolean haveResource(Entity user) {
        return user instanceof Player player && player.pouch().count(Ammo.BOTTLE) >= useCost;
    }

    @Override
    public void subtractResource(Entity user) {
        if (user instanceof Player player) {
            player.pouch().use(Ammo.BOTTLE, useCost);
        }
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
    protected void affectNpc(Entity npc) {
        breakOn(npc);
    }

    private void breakOn(Entity target) {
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
