package domain.usecase.world;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

import domain.model.game.GameDimensions;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.object.WorldObjectUseCase;

/**
 * Answers "if this entity takes one step in the direction it faces, what does
 * it bump into?". Every check sets entity.isBlocked() when the step is blocked.
 * No entity is modified apart from that flag.
 */
public class CollisionCheckerUseCase {

    /** Returned by the index checks when nothing was touched. */
    public static final int NO_HIT = 999;

    private final GameDimensions dimensions;
    private final TileMapUseCase tileMapUseCase;
    private final WorldUseCase worldUseCase;
    private final Supplier<? extends EntityUseCase> player;

    /**
     * @param dimensions     tile size, not null
     * @param tileMapUseCase which tiles are solid, not null
     * @param worldUseCase   the entities of every map, not null
     * @param player         gives the player (created after this checker), not null
     * @throws NullPointerException if an argument is null
     */
    public CollisionCheckerUseCase(GameDimensions dimensions, TileMapUseCase tileMapUseCase, WorldUseCase worldUseCase,
            Supplier<? extends EntityUseCase> player) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.tileMapUseCase = Objects.requireNonNull(tileMapUseCase, "tileMap");
        this.worldUseCase = Objects.requireNonNull(worldUseCase, "world");
        this.player = Objects.requireNonNull(player, "player");
    }

    /** Blocks the entity if the next step would put its leading edge on a solid tile. */
    public void checkTile(EntityUseCase entityUseCase) {
        if (isWallAhead(entityUseCase, entityUseCase.direction(), entityUseCase.speed())) {
            entityUseCase.block();
        }
    }

    /**
     * Only looks: nothing happens to the entity.
     *
     * @param entityUseCase who would walk, not null
     * @param way           which way, not null
     * @param pixels        how far
     * @return true if its leading edge would be on a solid tile
     */
    public boolean isWallAhead(EntityUseCase entityUseCase, Direction way, int pixels) {
        Box box = entityUseCase.solidBoxInWorld().movedBy(way.dx() * pixels, way.dy() * pixels);
        int left = box.x();
        int right = box.right();
        int top = box.y();
        int bottom = box.bottom();

        boolean swims = entityUseCase.canSwim();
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
        boolean swimsThrough = swims && tileMapUseCase.isWater(worldUseCase.currentMap(), col, row);
        return tileMapUseCase.isSolid(worldUseCase.currentMap(), col, row) && !swimsThrough;
    }

    /**
     * Items on the current map. Solid items (doors, chests) block the step.
     *
     * @param player true if the entity is the player (only the player can pick items up)
     * @return slot of the item touched (only for the player), or NO_HIT
     */
    public int checkObject(EntityUseCase entityUseCase, boolean player) {
        ItemUseCase[] objects = worldUseCase.objectsHere();
        int index = NO_HIT;
        for (int i = 0; i < objects.length; i++) {
            if (objects[i] == null || !touchesAfterStep(entityUseCase, objects[i])) {
                continue;
            }
            if (objects[i].isSolid()) {
                entityUseCase.block();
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
    public int checkEntity(EntityUseCase entityUseCase, EntityUseCase[][] target) {
        return checkEntity(entityUseCase, target, other -> true);
    }

    /**
     * The same, but only some of them count: the others are neither touched nor in the way.
     *
     * @param target one of the [map][slot] arrays of World, not null
     * @param counts which ones count, not null
     * @return slot of the last entity touched, or NO_HIT
     */
    public int checkEntity(EntityUseCase entityUseCase, EntityUseCase[][] target, Predicate<EntityUseCase> counts) {
        EntityUseCase[] others = target[worldUseCase.currentMap()];
        int index = NO_HIT;
        for (int i = 0; i < others.length; i++) {
            if (others[i] != null && others[i] != entityUseCase && counts.test(others[i])
                    && touchesAfterStep(entityUseCase, others[i])) {
                if (!isLeaving(entityUseCase, others[i])) {
                    entityUseCase.block();
                }
                index = i;
            }
        }
        return index;
    }

    /** @return true (and blocks the entity) if its next step touches the player */
    public boolean checkPlayer(EntityUseCase entityUseCase) {
        boolean contact = touchesAfterStep(entityUseCase, player.get());
        if (contact) {
            entityUseCase.block();
        }
        return contact;
    }

    private static boolean touchesAfterStep(EntityUseCase entityUseCase, WorldObjectUseCase other) {
        return boxAfterStep(entityUseCase).intersects(other.solidBoxInWorld());
    }

    // Coming out of a door they may end up on top of somebody: they can always step away
    private static boolean isLeaving(EntityUseCase entityUseCase, WorldObjectUseCase other) {
        Box now = entityUseCase.solidBoxInWorld();
        Box there = other.solidBoxInWorld();
        return now.intersects(there) && distance(boxAfterStep(entityUseCase), there) > distance(now, there);
    }

    // From centre to centre, twice as long: no halves
    private static int distance(Box one, Box other) {
        return Math.abs(2 * one.x() + one.width() - 2 * other.x() - other.width())
                + Math.abs(2 * one.y() + one.height() - 2 * other.y() - other.height());
    }

    // The entity's solid area in world coordinates, moved one step forward
    private static Box boxAfterStep(EntityUseCase entityUseCase) {
        return entityUseCase.solidBoxInWorld().movedBy(entityUseCase.direction().dx() * entityUseCase.speed(),
                entityUseCase.direction().dy() * entityUseCase.speed());
    }
}
