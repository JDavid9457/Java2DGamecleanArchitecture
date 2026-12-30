package domain.usecase.entity;

import java.util.function.IntConsumer;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;

/** Something that happens around a place and hurts whoever is near. Its pictures are three tiles wide. */
abstract class AreaEffectUseCase extends EntityUseCase {

    /** Side of its pictures, in tiles. */
    protected static final int TILES = 3;

    private final EntityUseCase origin;
    private final int originX;
    private final int originY;
    private final String images;

    /**
     * @param game   the place, not null
     * @param origin what it comes from, right in its middle; not null
     * @param images name of its pictures, without the number; not null
     */
    protected AreaEffectUseCase(Surroundings game, EntityUseCase origin, String images) {
        super(game);
        this.origin = origin;
        this.originX = origin.worldX();
        this.originY = origin.worldY();
        this.images = images;
        moveTo(originX, originY);
        showPicture(1);
    }

    /** Its pictures go around the place; until then it is where it started. */
    protected void spreadOut() {
        int tile = game.dimensions().tileSize();
        moveTo(originX - tile, originY - tile);
    }

    /**
     * @param reach in pixels, between centers
     * @param hurt  what happens to each monster near enough, given its slot. The one it comes from is left out,
     *              and so are the player's robots if it comes from the player's side
     */
    protected void forEachMonsterWithin(int reach, IntConsumer hurt) {
        EntityUseCase[] monsters = game.world().monstersHere();
        for (int i = 0; i < monsters.length; i++) {
            EntityUseCase monster = monsters[i];
            boolean spared = monster == null || monster == origin || monster.isDying()
                    || origin.isOnPlayersSide() && monster.isOnPlayersSide();
            if (!spared && reaches(monster, reach)) {
                hurt.accept(i);
            }
        }
    }

    /** @return true if they are that close, in pixels between centers */
    protected boolean reaches(EntityUseCase who, int reach) {
        Box box = who.solidBoxInWorld();
        int half = game.dimensions().tileSize() / 2;
        int dx = box.x() + box.width() / 2 - (originX + half);
        int dy = box.y() + box.height() / 2 - (originY + half);
        return Math.hypot(dx, dy) <= reach;
    }

    /** @return the hit it gives to someone, outwards, of that edge */
    protected ImpactUseCase impactOn(EntityUseCase who, Edge edge) {
        Direction away = Direction.toward(who.worldX() - originX, who.worldY() - originY);
        return new ImpactUseCase(away, originX, originY, edge);
    }

    /** @param number of the picture that is seen now, &gt;= 1 */
    protected void showPicture(int number) {
        Sprite picture = new Sprite(images + number, TILES, TILES);
        look().useFramesForAllDirections(picture, picture);
    }
}
