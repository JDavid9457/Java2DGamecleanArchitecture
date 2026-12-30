package domain.usecase.projectile;

import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Flames;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/**
 * A bottle with a burning rag that the player throws (Q key): where it breaks,
 * on an enemy, against a wall or on the ground, the ground catches fire.
 */
public class Molotov extends PouchProjectile {

    private static final String IMAGE = "projectile/molotov_";
    private static final int SPEED = 6;
    private static final int LIFETIME_FRAMES = 36;
    private static final int SPARKS = 0xFF9A2E; // orange

    public Molotov(Surroundings game) {
        super(game, Ammo.MOLOTOV);
        name = GameText.MOLOTOV;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = 0;
        look().useFramesForAllDirections(Sprite.tile(IMAGE + 1), Sprite.tile(IMAGE + 2));
    }

    @Override
    public boolean isOnPlayersSide() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (!alive) {
            events().playSound(SoundId.GLASS);
            Flames.at(game, this);
        }
    }

    // The bottle itself does nothing: the fire does
    @Override
    protected void affectMonster(int monsterIndex) {
        // It only breaks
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
