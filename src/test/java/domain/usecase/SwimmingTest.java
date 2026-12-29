package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.monster.Zombie;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.projectile.Bullet;
import domain.usecase.text.GameText;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Only the player goes into the water: slowly and unarmed. Shots fly over it. */
class SwimmingTest {

    private static final int TILE = 48;
    private static final int WATER = 12;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), events);
    private final Player player = game.player();
    private int map;
    private int col;
    private int row;

    // A pond: the three columns right of the player
    private void pondOnTheRight() {
        game.tileMap().setSolid(WATER, true);
        game.tileMap().setWater(WATER, true);
        map = game.world().currentMap();
        col = (player.worldX() + TILE / 2) / TILE;
        row = (player.worldY() + TILE / 2) / TILE;
        for (int c = col + 1; c <= col + 3; c++) {
            for (int r = row - 2; r <= row + 2; r++) {
                game.tileMap().setTile(map, c, r, WATER);
            }
        }
    }

    private void putPlayerInTheWater() {
        pondOnTheRight();
        player.moveTo((col + 2) * TILE, player.worldY());
        player.update();
    }

    @Test
    void walkingIntoTheWaterThePlayerSwims() {
        pondOnTheRight();
        input.held.add(GameAction.RIGHT);

        for (int frame = 0; frame < 30; frame++) {
            player.update();
        }

        assertTrue(player.isSwimming());
        assertTrue(events.sounds.contains(SoundId.SPLASH));
        assertTrue(events.messages.contains(GameText.SWIMMING.text()));
    }

    // The swimmer is drawn where the feet are: with them on the grass it would sink into the ground
    @Test
    void withTheFeetStillOnTheGrassThePlayerDoesNotSwim() {
        pondOnTheRight();
        int shore = (row + 3) * TILE;

        player.moveTo((col + 2) * TILE, shore - TILE + 8);
        player.update();
        assertFalse(player.isSwimming());

        player.moveTo((col + 2) * TILE, shore - TILE);
        player.update();
        assertTrue(player.isSwimming());
    }

    @Test
    void comingFromAboveThePlayerDoesNotSwimUntilHalfInTheWater() {
        pondOnTheRight();
        int shore = (row - 2) * TILE;

        player.moveTo((col + 2) * TILE, shore - TILE + 8);
        player.update();
        assertFalse(player.isSwimming());

        player.moveTo((col + 2) * TILE, shore - TILE / 3);
        player.update();
        assertTrue(player.isSwimming());
    }

    @Test
    void alongTheShoreThePlayerCannotWalkOnTheWater() {
        pondOnTheRight();

        for (int r = row - 2; r <= row + 2; r++) {
            for (int x = (col + 1) * TILE; x <= (col + 3) * TILE; x += 8) {
                player.moveTo(x, r * TILE);
                player.update();
                assertTrue(player.isSwimming(), "row " + r + ", x " + x);
            }
        }
    }

    @Test
    void withOnlyOneFootInTheWaterThePlayerDoesNotSwim() {
        pondOnTheRight();

        player.moveTo(col * TILE + TILE / 2 + 4, row * TILE);
        player.update();

        assertFalse(player.isSwimming());
    }

    @Test
    void monstersCannotGoIntoTheWater() {
        pondOnTheRight();
        Zombie zombie = new Zombie(game);
        zombie.moveTo(col * TILE, row * TILE);
        zombie.pushBack(Direction.RIGHT, TILE);

        game.collisionChecker().checkTile(zombie);

        assertTrue(zombie.isBlocked());
    }

    @Test
    void inTheWaterThePlayerIsSlow() {
        putPlayerInTheWater();

        assertEquals(2, player.speed());
    }

    @Test
    void inTheWaterNoWeaponWorks() {
        putPlayerInTheWater();
        player.pouch().add(Ammo.STONE, 5);
        input.held.add(GameAction.THROW);

        player.pressEnter();
        player.update();

        assertFalse(player.isAttacking());
        assertEquals(5, player.pouch().count(Ammo.STONE));
    }

    @Test
    void outOfTheWaterItIsOver() {
        putPlayerInTheWater();

        player.moveTo((col - 1) * TILE, player.worldY());
        player.update();

        assertFalse(player.isSwimming());
    }

    @Test
    void aBulletFliesOverTheWater() {
        pondOnTheRight();
        Bullet bullet = new Bullet(game, 1, 0);
        player.face(Direction.RIGHT);
        bullet.launchFrom(player);

        for (int frame = 0; frame < 6; frame++) {
            bullet.update();
        }

        assertTrue(bullet.isAlive());
    }
}
