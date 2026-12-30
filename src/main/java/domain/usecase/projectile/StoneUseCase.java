package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.ProjectileUseCase;

/**
 * A small stone the player throws (G key). Costs one of the stones they
 * carry. It does not hurt: it knocks a monster out for five seconds.
 */
public class StoneUseCase extends ProjectileUseCase {

    private static final String STONE_IMAGE = "projectile/stone";
    private static final int SPEED = 8;
    private static final int LIFETIME_FRAMES = 40;
    private static final int ATTACK = 0;
    private static final int KNOCK_OUT_FRAMES = 5 * 60;
    private static final int COST = 1;
    private static final int SPLINTERS = 0x8C8C96; // grey

    public StoneUseCase(Surroundings game) {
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
    public boolean haveResource(EntityUseCase user) {
        return user instanceof PlayerUseCase playerUseCase && playerUseCase.belongings().stones() >= useCost;
    }

    @Override
    public void subtractResource(EntityUseCase user) {
        if (user instanceof PlayerUseCase playerUseCase) {
            playerUseCase.belongings().useStones(useCost);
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
