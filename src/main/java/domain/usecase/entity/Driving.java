package domain.usecase.entity;

import java.util.List;

import domain.model.character.Edge;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.usecase.text.GameText;
import domain.usecase.world.CollisionChecker;

/**
 * The player at the wheel: twice as fast as walking, running over any enemy
 * in the way, and out of reach of their hands (not of their bullets). It does
 * not go into the water nor through doors.
 */
class Driving {

    private static final int SPEED = 8;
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
    private final Player player;
    private Vehicle vehicle;
    private int frames;

    Driving(PlayerSurroundings game, Player player) {
        this.game = game;
        this.player = player;
    }

    boolean isActive() {
        return vehicle != null;
    }

    void start(Vehicle chosen) {
        vehicle = chosen;
        chosen.seat(player);
        player.takeUp(BUMPERS);
        frames = 0;
        game.events().playSound(SoundId.ENGINE_START);
        game.events().showMessage(GameText.DRIVING_HELP.text());
    }

    /** Out of it at once, wherever the player is taken (a new game). */
    void leave() {
        if (isActive()) {
            vehicle = null;
            player.takeUp(Player.SOLID_AREA);
        }
    }

    /** One frame at the wheel. */
    void update(boolean wantsToGetOut, boolean canSteer) {
        if (wantsToGetOut) {
            getOut();
            return;
        }
        boolean moving = canSteer && isSteering();
        if (moving) {
            player.steer();
            roll();
            if (frames++ % MOTOR_EVERY == 0) {
                game.events().playSound(SoundId.MOTOR);
            }
        }
        vehicle.carry(player, moving);
    }

    private boolean isSteering() {
        return game.input().isHeld(GameAction.UP) || game.input().isHeld(GameAction.DOWN)
                || game.input().isHeld(GameAction.LEFT) || game.input().isHeld(GameAction.RIGHT);
    }

    private void roll() {
        player.speed = SPEED;
        player.collisionOn = false;
        CollisionChecker checker = game.collisionChecker();
        checker.checkTile(player);
        player.touchThings();
        checker.checkEntity(player, game.world().npcs, other -> other != vehicle);
        checker.checkEntity(player, game.world().interactiveTiles);
        boolean blocked = player.collisionOn;
        runOver(checker.checkEntity(player, game.world().monsters, Entity::isHostile));
        if (!blocked) {
            player.moveForward(player.direction());
        }
    }

    private void runOver(int monster) {
        player.combat().damageMonster(monster,
                new PlayerCombat.Hit(CRASH_ATTACK, CRASH_PUSH, Impact.of(player, Edge.BLUNT)));
    }

    private void getOut() {
        int x = player.worldX();
        int y = player.worldY();
        for (Side side : SIDES) {
            player.moveTo(x + side.dx(), y + side.dy());
            if (isFree(Player.SOLID_AREA.movedBy(player.worldX(), player.worldY()))) {
                leave();
                game.callCompanions();
                return;
            }
        }
        player.moveTo(x, y);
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
