package domain.usecase.villager;

import java.util.Objects;
import java.util.Optional;

import domain.model.errand.Errand;
import domain.model.game.TileLocation;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.entity.Surroundings;

/**
 * Someone of the village: they stroll near the place they were put at, talk to
 * the player, may want something from them, and go home at night.
 */
public class Villager extends Entity {

    private static final int STEPS = 8;
    /** How far they stroll from their place, in tiles. */
    public static final int STROLL_TILES = 3;
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    private final Neighbour who;
    private final Errand errand;
    private int placeX;
    private int placeY;

    /** Someone who wants nothing. */
    public Villager(Surroundings game, Neighbour who) {
        this(game, who, Errand.NONE);
    }

    /**
     * @param game   the place, not null
     * @param who    who it is, not null
     * @param errand what they want from the player, not null
     */
    public Villager(Surroundings game, Neighbour who, Errand errand) {
        super(game);
        this.who = Objects.requireNonNull(who, "who");
        this.errand = Objects.requireNonNull(errand, "errand");
        type = EntityType.NPC;
        name = who.displayName();
        direction = Direction.DOWN;
        speed = 1;
        solidArea = SOLID_AREA;
        useFigureSprites(who.sprites(), STEPS);
        dialogues = who.dialogues();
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
        int far = STROLL_TILES * game.dimensions().tileSize();
        int dx = placeX - worldX;
        int dy = placeY - worldY;
        if (Math.max(Math.abs(dx), Math.abs(dy)) > far) {
            direction = Direction.toward(dx, dy);
        } else {
            wanderRandomly();
        }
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
        return worldX + SOLID_AREA.x() + SOLID_AREA.width() / 2;
    }

    private int centerY() {
        return worldY + SOLID_AREA.y() + SOLID_AREA.height() / 2;
    }

    private int tileOf(int pixels) {
        return Math.floorDiv(pixels, game.dimensions().tileSize());
    }

    @Override
    public void speak() {
        Optional<String> wish = errand.talk();
        if (wish.isEmpty()) {
            super.speak();
            return;
        }
        events().showDialogue(wish.get());
        direction = game.player().direction().opposite();
    }

    @Override
    public Optional<TileLocation> home() {
        return Optional.of(who.home());
    }
}
