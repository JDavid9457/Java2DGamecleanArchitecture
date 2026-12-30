package domain.usecase.villager;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.EntityType;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;

import java.util.List;

/** Someone peaceful who strolls near the place they were put at, and never stops in a doorway. */
public abstract class StrollerUseCase extends EntityUseCase {

    /** How far they stroll from their place, in tiles. */
    public static final int STROLL_TILES = 3;

    private int placeX;
    private int placeY;

    /** @param game the place, not null */
    protected StrollerUseCase(Surroundings game) {
        super(game);
        type = EntityType.NPC;
        direction = Direction.DOWN;
        speed = 1;
    }

    /** Put there, that is their place from now on. */
    @Override
    public void moveTo(int x, int y) {
        super.moveTo(x, y);
        placeX = x;
        placeY = y;
    }

    @Override
    public void setAction() {
        if (isDoorway(tileOf(centerX()), tileOf(centerY()))) {
            leaveDoorway();
            return;
        }
        if (isGoingTooFar(direction)) {
            direction = direction.opposite();
            keepGoing();
        }
        wanderRandomly();
    }

    // Far from its place, back to it if the way is open
    @Override
    protected Direction chooseWay(List<Direction> open) {
        Direction home = Direction.toward(placeX - worldX, placeY - worldY);
        List<Direction> near = open.stream().filter(way -> !isGoingTooFar(way)).toList();
        boolean isFar = isGoingTooFar(home.opposite());
        if (isFar && near.contains(home)) {
            return home;
        }
        return super.chooseWay(near.isEmpty() ? open : near);
    }

    // Already as far as it strolls, and that way would take it farther
    private boolean isGoingTooFar(Direction way) {
        int gone = (worldX - placeX) * way.dx() + (worldY - placeY) * way.dy();
        return gone >= STROLL_TILES * game.dimensions().tileSize();
    }

    // Nobody stops at a door: the player could not go in or out
    @Override
    public void checkCollision() {
        super.checkCollision();
        int half = game.dimensions().tileSize() / 2;
        int col = tileOf(centerX() + direction.dx() * half);
        int row = tileOf(centerY() + direction.dy() * half);
        boolean isInOne = isDoorway(tileOf(centerX()), tileOf(centerY()));
        if (!isInOne && isDoorway(col, row)) {
            collisionOn = true;
        }
    }

    // The street is below the doors of the houses, and the room above their mats
    private void leaveDoorway() {
        boolean isWallAbove = isSolid(tileOf(centerX()), tileOf(centerY()) - 1);
        direction = isWallAbove ? Direction.DOWN : Direction.UP;
    }

    // A gap one tile wide between two walls
    private boolean isDoorway(int col, int row) {
        return !isSolid(col, row) && isSolid(col - 1, row) && isSolid(col + 1, row);
    }

    private boolean isSolid(int col, int row) {
        return game.tileMap().isSolid(game.world().currentMap(), col, row);
    }

    private int centerX() {
        return worldX + solidArea.x() + solidArea.width() / 2;
    }

    private int centerY() {
        return worldY + solidArea.y() + solidArea.height() / 2;
    }

    private int tileOf(int pixels) {
        return Math.floorDiv(pixels, game.dimensions().tileSize());
    }
}
