package domain.usecase.vehicle;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Player;
import domain.usecase.entity.Smoke;
import domain.usecase.entity.Surroundings;
import domain.usecase.entity.Vehicle;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.TruckPart;
import domain.usecase.text.GameText;
import domain.usecase.world.World;

/**
 * The old pickup abandoned south of the village. Speaking to it (Enter) fits a
 * part the player carries, tells what is missing, or, once it runs, gets the
 * player in. A robot nearby helps: the work takes half as long.
 */
public class Truck extends Entity implements Vehicle {

    /** How many tiles wide and high it is. */
    public static final int TILES = 2;

    /** How long fitting a part takes, alone. */
    static final int WORK_FRAMES = 4 * 60;

    private static final String SPRITES = "vehicle/truck";
    private static final Sprite BROKEN = new Sprite("vehicle/truck_broken", TILES, TILES);
    private static final Box FROM_THE_SIDE = new Box(4, 36, 88, 50);
    private static final Box FROM_THE_FRONT = new Box(18, 14, 60, 74);
    // The driver's tile inside the picture
    private static final int SEAT_X = 24;
    private static final int SEAT_Y = 40;
    private static final int HELPER_TILES = 5;
    private static final int CLANK_EVERY = 30;
    private static final int WHEEL_PICTURES = 4;
    private static final int SMOKE_EVERY = 12;
    // The exhaust pipe, from its middle, behind it
    private static final int TAIL = 40;
    private static final ParticleStyle SPARKS = new ParticleStyle(0xFFD24A, 5, 2, 18);

    private final Wheels wheels = new Wheels(SPRITES + "_driven", TILES, WHEEL_PICTURES);
    private boolean dressedAsFixed;
    private boolean partsScattered;
    private int frames;

    public Truck(Surroundings game) {
        super(game);
        type = EntityType.NPC;
        name = GameText.TRUCK;
        direction = Direction.RIGHT;
        dress();
    }

    /**
     * @param world the world, not null
     * @return the truck, if it is on the map the player is on
     */
    public static Optional<Truck> in(World world) {
        return Stream.of(world.npcsHere()).filter(Truck.class::isInstance).map(Truck.class::cast).findFirst();
    }

    private void dress() {
        dressedAsFixed = game.truck().isFixed();
        if (dressedAsFixed) {
            look().useBigSprites(SPRITES, TILES);
        } else {
            look().useFramesForAllDirections(BROKEN, BROKEN);
        }
        boolean sideways = direction.dx() != 0 || !dressedAsFixed;
        solidArea = sideways ? FROM_THE_SIDE : FROM_THE_FRONT;
    }

    /** It stands where it was left, also after loading a game, and lets sparks out while it is being repaired. */
    @Override
    public void update() {
        frames++;
        if (!partsScattered) {
            partsScattered = true;
            new SpareParts(game).scatter();
        }
        game.truck().parking().ifPresent(place -> {
            moveTo(place.x(), place.y());
            face(place.facing());
        });
        dress();
        keepTheDriverIn();
        if (isBeingRepaired() && frames % CLANK_EVERY == 0) {
            events().playSound(SoundId.CLANK);
            sparkle();
        }
    }

    // A game saved at the wheel goes on at the wheel: otherwise the player would be stuck inside
    private void keepTheDriverIn() {
        Player player = game.player();
        if (dressedAsFixed && !player.isDriving() && player.solidBoxInWorld().intersects(solidBoxInWorld())) {
            player.getInto(this);
        }
    }

    private boolean isBeingRepaired() {
        return game.player().work().isActive();
    }

    private void sparkle() {
        Entity spot = new Entity(game) {
            @Override
            public ParticleStyle getParticleStyle() {
                return SPARKS;
            }
        };
        int tile = game.dimensions().tileSize();
        spot.moveTo(worldX + tile / 2, worldY + tile / 2);
        generateParticle(spot, spot);
    }

    private void letSmokeOut() {
        Entity pipe = new Entity(game);
        int tile = game.dimensions().tileSize();
        pipe.moveTo(worldX + tile / 2 - direction.dx() * TAIL, worldY + tile / 2 - direction.dy() * TAIL + tile / 3);
        game.world().particles.add(new Smoke(game, pipe));
    }

    /** @return how it looks: with somebody at the wheel, its wheels go round and it takes the bends */
    @Override
    public Sprite walkFrame() {
        return dressedAsFixed && game.player().isDriving() ? wheels.picture() : super.walkFrame();
    }

    /** @return the pictures of it being driven, for checking that they exist; never null */
    public List<Sprite> drivenPictures() {
        return wheels.all();
    }

    @Override
    public void speak() {
        TruckState state = game.truck();
        if (state.isFixed()) {
            game.player().getInto(this);
            return;
        }
        new SpareParts(game).scatter();
        Optional<Item> part = carriedPart();
        if (part.isPresent()) {
            repairWith(part.get());
        } else {
            events().showDialogue(GameText.truckNeeds(state));
        }
    }

    private Optional<Item> carriedPart() {
        return game.player().inventory().items().stream()
                .filter(item -> item instanceof TruckPart part && game.truck().missing(part.part()) > 0).findFirst();
    }

    private void repairWith(Item item) {
        Player player = game.player();
        boolean helped = helperNear();
        CarPart part = ((TruckPart) item).part();
        events().showMessage(helped ? GameText.REPAIRING_TOGETHER.text() : GameText.REPAIRING.text());
        player.workOn(helped ? WORK_FRAMES / 2 : WORK_FRAMES, () -> {
            ItemBag.takeOne(player.inventory(), item);
            fit(part);
        });
    }

    private boolean helperNear() {
        int far = HELPER_TILES * game.dimensions().tileSize();
        return Stream.of(game.world().monstersHere())
                .anyMatch(robot -> robot != null && robot.isOnPlayersSide() && !robot.isDying()
                        && Math.abs(robot.worldX() - worldX) <= far && Math.abs(robot.worldY() - worldY) <= far);
    }

    /**
     * Fits a part: brought by a robot, or after the player's work.
     *
     * @param part not null
     */
    public void fit(CarPart part) {
        if (!game.truck().fit(part)) {
            return;
        }
        sparkle();
        dress();
        if (game.truck().isFixed()) {
            events().playSound(SoundId.ENGINE_START);
            events().showDialogue(GameText.TRUCK_FIXED.text());
        } else {
            events().playSound(SoundId.POWER_UP);
            events().showMessage(GameText.PART_FITTED.formatted(GameText.partName(part)));
        }
    }

    @Override
    public void seat(Entity driver) {
        driver.moveTo(worldX + SEAT_X, worldY + SEAT_Y);
        driver.face(direction);
        wheels.point(direction);
    }

    @Override
    public void carry(Entity driver, int pace) {
        moveTo(driver.worldX() - SEAT_X, driver.worldY() - SEAT_Y);
        face(driver.direction());
        game.truck().park(new TruckState.Parking(worldX, worldY, direction));
        wheels.roll(direction, pace);
        if (pace > 0 && frames % SMOKE_EVERY == 0) {
            letSmokeOut();
        }
    }

    // While it is driven nobody can count on where it will be
    @Override
    public boolean isObstacle() {
        return !game.player().isDriving();
    }

    // It does not go home at night
    @Override
    public boolean comesOutAtNight() {
        return true;
    }

    // A bottle or a stone does nothing to it
    @Override
    public void makeDizzy(int time) {
        // It is made of iron
    }

    // It stands on its wheels, a tile lower than its picture starts
    @Override
    public int depth() {
        return worldY + SEAT_Y;
    }
}
