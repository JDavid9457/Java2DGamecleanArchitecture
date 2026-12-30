package domain.usecase.projectile;

import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Explosion;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;
import domain.usecase.world.CollisionChecker;

/**
 * A grenade the player throws (E key): it rolls about four tiles, or until it
 * meets a wall or an enemy, lies there beeping and blows up, hurting whoever
 * is near, the player too, but not their robots.
 */
public class Grenade extends PouchProjectile {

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

    public Grenade(Surroundings game) {
        super(game, Ammo.GRENADE);
        name = GameText.GRENADE;
        speed = SPEED;
        attack = 0;
        look().useFramesForAllDirections(off, off);
    }

    @Override
    public void launchFrom(Entity user) {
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
            Explosion.at(game, this, STRENGTH);
        }
    }

    private void roll() {
        rollingLeft--;
        boolean enemy = game.collisionChecker().checkEntity(this, game.world().monsters,
                Entity::isHostile) != CollisionChecker.NO_HIT;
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
            events().playSound(SoundId.BEEP);
        }
        Sprite now = moment < BLINK_FRAMES / 2 ? lit : off;
        look().useFramesForAllDirections(now, now);
    }
}
