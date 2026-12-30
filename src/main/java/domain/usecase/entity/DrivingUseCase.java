package domain.usecase.entity;

import java.util.List;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.usecase.vehicle.gateway.Vehicle;
import domain.model.character.Edge;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.usecase.world.CollisionCheckerUseCase;

/**
 * The player at the wheel: it picks up speed little by little until it goes
 * twice as fast as walking, slows down on each bend and rolls on for a moment
 * when the keys are let go. It runs over any enemy in the way, and nobody
 * reaches the player with their hands (their bullets do). It does not go into
 * the water nor through doors.
 */
class DrivingUseCase {

    private static final double SPEED = 8;
    private static final double STARTING_SPEED = 2;
    private static final double PICK_UP = 0.22;
    private static final double SLOW_DOWN = 0.45;
    // What is left of the speed after a bend
    private static final double AFTER_A_BEND = 0.55;
    // From this speed on, whoever is in the way is run over, and a wall makes noise
    private static final int CRASH_SPEED = 4;
    private static final Box BUMPERS = new Box(2, 10, 44, 36);
    private static final int CRASH_ATTACK = 14;
    private static final int CRASH_PUSH = 8;
    private static final int MOTOR_EVERY = 38;
    // Where to get out, in order: by the doors, then behind or in front
    private record Side(int dx, int dy) {
    }

    private static final List<Side> SIDES = List.of(new Side(64, 0), new Side(-64, 0), new Side(0, 46),
            new Side(0, -84));

    private final PlayerSurroundings game;
    private final PlayerUseCase playerUseCase;
    private Vehicle vehicle;
    private int frames;
    private double pace;

    DrivingUseCase(PlayerSurroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
    }

    boolean isActive() {
        return vehicle != null;
    }

    void start(Vehicle chosen) {
        vehicle = chosen;
        chosen.seat(playerUseCase);
        playerUseCase.takeUp(BUMPERS);
        frames = 0;
        pace = 0;
        game.events().playSound(SoundId.ENGINE_START);
        game.events().showMessage(GameText.DRIVING_HELP.text());
    }

    /** Out of it at once, wherever the player is taken (a new game). */
    void leave() {
        if (isActive()) {
            vehicle = null;
            playerUseCase.takeUp(PlayerUseCase.SOLID_AREA);
        }
    }

    /** One frame at the wheel. */
    void update(boolean wantsToGetOut, boolean canSteer) {
        if (wantsToGetOut) {
            getOut();
            return;
        }
        if (canSteer && isSteering()) {
            accelerate();
            if (frames++ % MOTOR_EVERY == 0) {
                game.events().playSound(SoundId.MOTOR);
            }
        } else {
            pace = Math.max(0, pace - SLOW_DOWN);
        }
        int pixels = (int) Math.round(pace);
        if (pixels > 0) {
            roll(pixels);
        }
        vehicle.carry(playerUseCase, pace > 0 ? pixels : 0);
    }

    private void accelerate() {
        Direction before = playerUseCase.direction();
        playerUseCase.steer();
        if (playerUseCase.direction() == before.opposite()) {
            pace = 0;
        } else if (playerUseCase.direction() != before) {
            pace *= AFTER_A_BEND;
        }
        pace = Math.min(SPEED, Math.max(STARTING_SPEED, pace + PICK_UP));
    }

    private boolean isSteering() {
        return game.input().isHeld(GameAction.UP) || game.input().isHeld(GameAction.DOWN)
                || game.input().isHeld(GameAction.LEFT) || game.input().isHeld(GameAction.RIGHT);
    }

    private void roll(int pixels) {
        playerUseCase.speed = pixels;
        playerUseCase.collisionOn = false;
        CollisionCheckerUseCase checker = game.collisionChecker();
        checker.checkTile(playerUseCase);
        playerUseCase.touchThings();
        checker.checkEntity(playerUseCase, game.world().npcs, other -> other != vehicle);
        checker.checkEntity(playerUseCase, game.world().interactiveTiles);
        boolean blocked = playerUseCase.collisionOn;
        int enemy = checker.checkEntity(playerUseCase, game.world().monsters, EntityUseCase::isHostile);
        if (pixels >= CRASH_SPEED) {
            runOver(enemy);
        }
        if (blocked) {
            stopAgainstIt(pixels);
        } else {
            playerUseCase.moveForward(playerUseCase.direction());
        }
    }

    private void stopAgainstIt(int pixels) {
        if (pixels >= CRASH_SPEED) {
            game.events().playSound(SoundId.CLANK);
        }
        pace = 0;
    }

    private void runOver(int monster) {
        playerUseCase.combat().damageMonster(monster,
                new PlayerCombatUseCase.Hit(playerUseCase.combat().forceNow(CRASH_ATTACK), CRASH_PUSH,
                        ImpactUseCase.of(playerUseCase, Edge.BLUNT)));
    }

    private void getOut() {
        int x = playerUseCase.worldX();
        int y = playerUseCase.worldY();
        for (Side side : SIDES) {
            playerUseCase.moveTo(x + side.dx(), y + side.dy());
            if (isFree(PlayerUseCase.SOLID_AREA.movedBy(playerUseCase.worldX(), playerUseCase.worldY()))) {
                leave();
                game.callCompanions();
                return;
            }
        }
        playerUseCase.moveTo(x, y);
        game.events().showMessage(GameText.NO_ROOM_TO_GET_OUT.text());
    }

    private boolean isFree(Box body) {
        int map = game.world().currentMap();
        int tile = game.dimensions().tileSize();
        boolean ground = List.of(new Side(body.x(), body.y()), new Side(body.right(), body.y()),
                new Side(body.x(), body.bottom()), new Side(body.right(), body.bottom())).stream()
                .noneMatch(corner -> game.tileMap().isSolid(map, Math.floorDiv(corner.dx(), tile),
                        Math.floorDiv(corner.dy(), tile)));
        return ground && game.world().solidThingsHere().noneMatch(thing -> thing.solidBoxInWorld().intersects(body));
    }
}
