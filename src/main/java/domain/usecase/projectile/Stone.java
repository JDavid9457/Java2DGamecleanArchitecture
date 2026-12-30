package domain.usecase.projectile;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Entity;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Player;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/**
 * A small stone the player throws (G key). Costs one of the stones they
 * carry. It does not hurt: it knocks a monster out for five seconds.
 */
public class Stone extends Projectile {

    private static final String STONE_IMAGE = "projectile/stone";
    private static final int SPEED = 8;
    private static final int LIFETIME_FRAMES = 40;
    private static final int ATTACK = 0;
    private static final int KNOCK_OUT_FRAMES = 5 * 60;
    private static final int COST = 1;
    private static final int SPLINTERS = 0x8C8C96; // grey

    public Stone(Surroundings game) {
        super(game);
        name = GameText.STONE;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = ATTACK;
        useCost = COST;
        alive = false;
        // A stone looks the same whatever the direction
        Sprite image = Sprite.tile(STONE_IMAGE);
        look().useFramesForAllDirections(image, image);
    }

    @Override
    public boolean haveResource(Entity user) {
        return user instanceof Player player && player.belongings().stones() >= useCost;
    }

    @Override
    public void subtractResource(Entity user) {
        if (user instanceof Player player) {
            player.belongings().useStones(useCost);
        }
    }

    @Override
    protected void affectMonster(int monsterIndex) {
        game.world().monstersHere()[monsterIndex].stun(KNOCK_OUT_FRAMES);
        events().playSound(SoundId.BLOCK);
    }

    @Override
    protected boolean stopsAtWalls() {
        return true;
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPLINTERS);
    }
}
