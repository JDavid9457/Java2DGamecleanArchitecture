package domain.usecase.entity;

import domain.model.character.Edge;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.text.GameText;

/**
 * A blast that hurts the player (their shield can stop it) and every monster
 * near it, and is then seen for a moment. It can also tear parts off the
 * monsters, or set off another one that explodes when it dies.
 */
public class Explosion extends Entity {

    /** How far it reaches, in pixels between centers (a tile is 48). */
    public static final int REACH = 84;

    private static final int PLAYER_DAMAGE = 4;
    private static final int MONSTER_DAMAGE = 8;
    private static final int PICTURES = 4;
    private static final int PICTURE_FRAMES = 6;
    private static final int TILES = 3;
    private static final String IMAGES = "effect/explosion_";

    private int frames;

    private Explosion(Surroundings game, Entity origin) {
        super(game);
        name = GameText.EXPLOSION;
        attack = PLAYER_DAMAGE;
        moveTo(origin.worldX(), origin.worldY());
        showPicture(1);
    }

    /**
     * Something blows up: everyone near is hurt at once.
     *
     * @param game   the place, not null
     * @param origin what blows up; it is not hurt itself. Not null
     */
    public static void at(Surroundings game, Entity origin) {
        Explosion blast = new Explosion(game, origin);
        game.events().playSound(SoundId.EXPLOSION);
        blast.hurtMonsters(origin);
        if (blast.reaches(game.player())) {
            game.player().combat().takeHit(blast);
        }
        // Its picture is three tiles wide, around what blew up
        int tile = game.dimensions().tileSize();
        blast.moveBy(-tile, -tile);
        game.world().particles.add(blast);
    }

    private void hurtMonsters(Entity origin) {
        Entity[] monsters = game.world().monstersHere();
        for (int i = 0; i < monsters.length; i++) {
            Entity monster = monsters[i];
            if (monster != null && monster != origin && !monster.isDying() && reaches(monster)) {
                Direction away = Direction.toward(monster.worldX() - worldX, monster.worldY() - worldY);
                Impact impact = new Impact(away, worldX, worldY, Edge.CUTTING);
                game.player().combat().damageMonster(i, new PlayerCombat.Hit(MONSTER_DAMAGE, 0, impact));
            }
        }
    }

    private boolean reaches(Entity who) {
        Box box = who.solidBoxInWorld();
        int half = game.dimensions().tileSize() / 2;
        int dx = box.x() + box.width() / 2 - (worldX + half);
        int dy = box.y() + box.height() / 2 - (worldY + half);
        return Math.hypot(dx, dy) <= REACH;
    }

    private void showPicture(int number) {
        Sprite picture = new Sprite(IMAGES + number, TILES, TILES);
        useFramesForAllDirections(picture, picture);
    }

    @Override
    public void update() {
        frames++;
        int picture = frames / PICTURE_FRAMES + 1;
        if (picture > PICTURES) {
            vanish();
        } else {
            showPicture(picture);
        }
    }

    // In front of everyone it covers
    @Override
    public int depth() {
        return worldY + TILES * game.dimensions().tileSize();
    }
}
