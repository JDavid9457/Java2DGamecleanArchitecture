package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.game.SoundId;
import domain.model.text.GameText;

/**
 * Fire on the ground: for a few seconds it burns whoever stands in it, monster
 * or player; neither the shield nor the vest helps. It does nothing to the
 * player's robots, and it cannot burn on water.
 */
public class FlamesUseCase extends AreaEffectUseCase {

    /** How far it reaches, in pixels between centers (a tile is 48). */
    public static final int REACH = 66;
    /** How long it burns, in frames. */
    public static final int BURNING_FRAMES = 5 * 60;
    private static final int ATTACK = 4;
    private static final int PLAYER_DAMAGE = 1;
    private static final int PICTURES = 3;
    private static final int PICTURE_FRAMES = 7;
    private static final String IMAGES = "effect/fire_";

    private int frames;

    private FlamesUseCase(Surroundings game, EntityUseCase origin) {
        super(game, origin, IMAGES);
        name = GameText.FLAMES;
    }

    /**
     * The ground catches fire, unless it is water: then it only splashes.
     *
     * @param game   the place, not null
     * @param origin what sets it on fire, not null
     */
    public static void at(Surroundings game, EntityUseCase origin) {
        int tile = game.dimensions().tileSize();
        int col = Math.floorDiv(origin.worldX() + tile / 2, tile);
        int row = Math.floorDiv(origin.worldY() + tile / 2, tile);
        if (game.tileMap().isWater(game.world().currentMap(), col, row)) {
            game.events().playSound(SoundId.SPLASH);
            return;
        }
        FlamesUseCase flamesUseCase = new FlamesUseCase(game, origin);
        flamesUseCase.spreadOut();
        game.events().playSound(SoundId.BURNING);
        game.world().particles.add(flamesUseCase);
    }

    // Whoever has just been hurt is not hurt again at once: that sets the pace
    @Override
    public void update() {
        frames++;
        if (frames > BURNING_FRAMES) {
            vanish();
            return;
        }
        showPicture(frames / PICTURE_FRAMES % PICTURES + 1);
        int strength = game.player().combat().forceNow(ATTACK);
        forEachMonsterWithin(REACH, i -> game.player().combat().damageMonster(i, new PlayerCombatUseCase.Hit(strength,
                0, impactOn(game.world().monstersHere()[i], Edge.BLUNT))));
        if (reaches(game.player(), REACH)) {
            game.player().combat().burn(PLAYER_DAMAGE);
        }
    }
}
