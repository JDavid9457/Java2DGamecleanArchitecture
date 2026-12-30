package domain.usecase.world;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

import domain.model.game.GameDimensions;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.item.Item;
import domain.usecase.map.TileMap;
import domain.usecase.object.WorldObject;

/**
 * Answers "if this entity takes one step in the direction it faces, what does
 * it bump into?". Every check sets entity.isBlocked() when the step is blocked.
 * No entity is modified apart from that flag.
 */
public class CollisionChecker {

    /** Returned by the index checks when nothing was touched. */
    public static final int NO_HIT = 999;

    private final GameDimensions dimensions;
    private final TileMap tileMap;
    private final World world;
    private final Supplier<? extends Entity> player;

    /**
     * @param dimensions tile size, not null
     * @param tileMap    which tiles are solid, not null
     * @param world      the entities of every map, not null
     * @param player     gives the player (created after this checker), not null
     * @throws NullPointerException if an argument is null
     */
    public CollisionChecker(GameDimensions dimensions, TileMap tileMap, World world, Supplier<? extends Entity> player) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.tileMap = Objects.requireNonNull(tileMap, "tileMap");
        this.world = Objects.requireNonNull(world, "world");
        this.player = Objects.requireNonNull(player, "player");
    }

    /** Blocks the entity if the next step would put its leading edge on a solid tile. */
    public void checkTile(Entity entity) {
        if (isWallAhead(entity, entity.direction(), entity.speed())) {
            entity.block();
        }
    }

    /**
     * Only looks: nothing happens to the entity.
     *
     * @param entity who would walk, not null
     * @param way    which way, not null
     * @param pixels how far
     * @return true if its leading edge would be on a solid tile
     */
    public boolean isWallAhead(Entity entity, Direction way, int pixels) {
        Box box = entity.solidBoxInWorld().movedBy(way.dx() * pixels, way.dy() * pixels);
        int left = box.x();
        int right = box.right();
        int top = box.y();
        int bottom = box.bottom();

        boolean swims = entity.canSwim();
        return switch (way) {
            case UP -> blocks(left, top, swims) || blocks(right, top, swims);
            case DOWN -> blocks(left, bottom, swims) || blocks(right, bottom, swims);
            case LEFT -> blocks(left, top, swims) || blocks(left, bottom, swims);
            case RIGHT -> blocks(right, top, swims) || blocks(right, bottom, swims);
        };
    }

    // Outside the map counts as solid, so nothing can walk off the edge; a swimmer goes into the water
    private boolean blocks(int worldX, int worldY, boolean swims) {
        if (worldX < 0 || worldY < 0) {
            return true;
        }
        int tile = dimensions.tileSize();
        int col = worldX / tile;
        int row = worldY / tile;
        boolean swimsThrough = swims && tileMap.isWater(world.currentMap(), col, row);
        return tileMap.isSolid(world.currentMap(), col, row) && !swimsThrough;
    }

    /**
     * Items on the current map. Solid items (doors, chests) block the step.
     *
     * @param player true if the entity is the player (only the player can pick items up)
     * @return slot of the item touched (only for the player), or NO_HIT
     */
    public int checkObject(Entity entity, boolean player) {
        Item[] objects = world.objectsHere();
        int index = NO_HIT;
        for (int i = 0; i < objects.length; i++) {
            if (objects[i] == null || !touchesAfterStep(entity, objects[i])) {
                continue;
            }
            if (objects[i].isSolid()) {
                entity.block();
            }
            if (player) {
                index = i;
            }
        }
        return index;
    }

    /**
     * NPCs, monsters, interactive tiles or projectiles of the current map.
     *
     * @param target one of the [map][slot] arrays of World, not null
     * @return slot of the last entity touched, or NO_HIT
     */
    public int checkEntity(Entity entity, Entity[][] target) {
        return checkEntity(entity, target, other -> true);
    }

    /**
     * The same, but only some of them count: the others are neither touched nor in the way.
     *
     * @param target one of the [map][slot] arrays of World, not null
     * @param counts which ones count, not null
     * @return slot of the last entity touched, or NO_HIT
     */
    public int checkEntity(Entity entity, Entity[][] target, Predicate<Entity> counts) {
        Entity[] others = target[world.currentMap()];
        int index = NO_HIT;
        for (int i = 0; i < others.length; i++) {
            if (others[i] != null && others[i] != entity && counts.test(others[i])
                    && touchesAfterStep(entity, others[i])) {
                if (!isLeaving(entity, others[i])) {
                    entity.block();
                }
                index = i;
            }
        }
        return index;
    }

    /** @return true (and blocks the entity) if its next step touches the player */
    public boolean checkPlayer(Entity entity) {
        boolean contact = touchesAfterStep(entity, player.get());
        if (contact) {
            entity.block();
        }
        return contact;
    }

    private static boolean touchesAfterStep(Entity entity, WorldObject other) {
        return boxAfterStep(entity).intersects(other.solidBoxInWorld());
    }

    // Coming out of a door they may end up on top of somebody: they can always step away
    private static boolean isLeaving(Entity entity, WorldObject other) {
        Box now = entity.solidBoxInWorld();
        Box there = other.solidBoxInWorld();
        return now.intersects(there) && distance(boxAfterStep(entity), there) > distance(now, there);
    }

    // From centre to centre, twice as long: no halves
    private static int distance(Box one, Box other) {
        return Math.abs(2 * one.x() + one.width() - 2 * other.x() - other.width())
                + Math.abs(2 * one.y() + one.height() - 2 * other.y() - other.height());
    }

    // The entity's solid area in world coordinates, moved one step forward
    private static Box boxAfterStep(Entity entity) {
        return entity.solidBoxInWorld().movedBy(entity.direction().dx() * entity.speed(), entity.direction().dy() * entity.speed());
    }
}
