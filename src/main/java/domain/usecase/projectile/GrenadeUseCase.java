package domain.usecase.projectile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.world.CollisionCheckerUseCase;

/**
 * A grenade the player throws (E key): it rolls about four tiles, or until it
 * meets a wall or an enemy, lies there beeping and blows up, hurting whoever
 * is near, the player too, but not their robots. The trees around fall.
 */
public class GrenadeUseCase extends PouchProjectileUseCase {

    /** Frames from the throw to the explosion. */
    public static final int FUSE_FRAMES = 80;
    private static final String IMAGE = "projectile/grenade_";
    private static final int SPEED = 7;
    private static final int ROLLING_FRAMES = 28;
    private static final int STRENGTH = 12;
    // It blinks and beeps every so many frames
    private static final int BLINK_FRAMES = 16;

    private final Sprite off = Sprite.tile(IMAGE + 1);
    private final Sprite lit = Sprite.tile(IMAGE + 2);
    private int rollingLeft;
    private int fuseLeft;

    public GrenadeUseCase(Surroundings game) {
        super(game, Ammo.GRENADE);
        name = GameText.GRENADE;
        speed = SPEED;
        attack = 0;
        look().useFramesForAllDirections(off, off);
    }

    @Override
    public void launchFrom(EntityUseCase user) {
        super.launchFrom(user);
        rollingLeft = ROLLING_FRAMES;
        fuseLeft = FUSE_FRAMES;
    }

    @Override
    public boolean isOnPlayersSide() {
        return true;
    }

    @Override
    public void update() {
        if (rollingLeft > 0) {
            roll();
        }
        blink();
        fuseLeft--;
        if (fuseLeft == 0) {
            alive = false;
            ExplosionUseCase.fellingTrees(game, this, game.player().combat().forceNow(STRENGTH));
        }
    }

    private void roll() {
        rollingLeft--;
        boolean enemy = game.collisionChecker().checkEntity(this, game.world().monsters,
                EntityUseCase::isHostile) != CollisionCheckerUseCase.NO_HIT;
        if (enemy || wallAhead()) {
            rollingLeft = 0;
        } else {
            moveForward(direction);
        }
    }

    // It rolls over water, like stones and bottles
    private boolean wallAhead() {
        int tile = game.dimensions().tileSize();
        int col = Math.floorDiv(worldX + direction.dx() * speed + tile / 2, tile);
        int row = Math.floorDiv(worldY + direction.dy() * speed + tile / 2, tile);
        int map = game.world().currentMap();
        return game.tileMap().isSolid(map, col, row) && !game.tileMap().isWater(map, col, row);
    }

    private void blink() {
        int moment = fuseLeft % BLINK_FRAMES;
        if (moment == 0) {
            emitSound(SoundId.BEEP);
        }
        Sprite now = moment < BLINK_FRAMES / 2 ? lit : off;
        look().useFramesForAllDirections(now, now);
    }
}
