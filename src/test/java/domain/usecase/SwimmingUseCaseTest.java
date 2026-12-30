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
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.projectile.BulletUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Only the player goes into the water: slowly and unarmed. Shots fly over it. */
class SwimmingUseCaseTest {

    private static final int TILE = 48;
    private static final int WATER = 12;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();
    private int map;
    private int col;
    private int row;

    // A pond: the three columns right of the player
    private void pondOnTheRight() {
        game.tileMap().setSolid(WATER, true);
        game.tileMap().setWater(WATER, true);
        map = game.world().currentMap();
        col = (playerUseCase.worldX() + TILE / 2) / TILE;
        row = (playerUseCase.worldY() + TILE / 2) / TILE;
        for (int c = col + 1; c <= col + 3; c++) {
            for (int r = row - 2; r <= row + 2; r++) {
                game.tileMap().setTile(map, c, r, WATER);
            }
        }
    }

    private void putPlayerInTheWater() {
        pondOnTheRight();
        playerUseCase.moveTo((col + 2) * TILE, playerUseCase.worldY());
        playerUseCase.update();
    }

    @Test
    void walkingIntoTheWaterThePlayerSwims() {
        pondOnTheRight();
        input.held.add(GameAction.RIGHT);

        for (int frame = 0; frame < 30; frame++) {
            playerUseCase.update();
        }

        assertTrue(playerUseCase.isSwimming());
        assertTrue(events.sounds.contains(SoundId.SPLASH));
        assertTrue(events.messages.contains(GameText.SWIMMING.text()));
    }

    // The swimmer is drawn where the feet are: with them on the grass it would sink into the ground
    @Test
    void withTheFeetStillOnTheGrassThePlayerDoesNotSwim() {
        pondOnTheRight();
        int shore = (row + 3) * TILE;

        playerUseCase.moveTo((col + 2) * TILE, shore - TILE + 8);
        playerUseCase.update();
        assertFalse(playerUseCase.isSwimming());

        playerUseCase.moveTo((col + 2) * TILE, shore - TILE);
        playerUseCase.update();
        assertTrue(playerUseCase.isSwimming());
    }

    @Test
    void comingFromAboveThePlayerDoesNotSwimUntilHalfInTheWater() {
        pondOnTheRight();
        int shore = (row - 2) * TILE;

        playerUseCase.moveTo((col + 2) * TILE, shore - TILE + 8);
        playerUseCase.update();
        assertFalse(playerUseCase.isSwimming());

        playerUseCase.moveTo((col + 2) * TILE, shore - TILE / 3);
        playerUseCase.update();
        assertTrue(playerUseCase.isSwimming());
    }

    @Test
    void alongTheShoreThePlayerCannotWalkOnTheWater() {
        pondOnTheRight();

        for (int r = row - 2; r <= row + 2; r++) {
            for (int x = (col + 1) * TILE; x <= (col + 3) * TILE; x += 8) {
                playerUseCase.moveTo(x, r * TILE);
                playerUseCase.update();
                assertTrue(playerUseCase.isSwimming(), "row " + r + ", x " + x);
            }
        }
    }

    @Test
    void withOnlyOneFootInTheWaterThePlayerDoesNotSwim() {
        pondOnTheRight();

        playerUseCase.moveTo(col * TILE + TILE / 2 + 4, row * TILE);
        playerUseCase.update();

        assertFalse(playerUseCase.isSwimming());
    }

    @Test
    void monstersCannotGoIntoTheWater() {
        pondOnTheRight();
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(col * TILE, row * TILE);
        zombieUseCase.pushBack(Direction.RIGHT, TILE);

        game.collisionChecker().checkTile(zombieUseCase);

        assertTrue(zombieUseCase.isBlocked());
    }

    @Test
    void inTheWaterThePlayerIsSlow() {
        putPlayerInTheWater();

        assertEquals(2, playerUseCase.speed());
    }

    @Test
    void inTheWaterNoWeaponWorks() {
        putPlayerInTheWater();
        playerUseCase.pouch().add(Ammo.STONE, 5);
        input.held.add(GameAction.THROW);

        playerUseCase.pressEnter();
        playerUseCase.update();

        assertFalse(playerUseCase.isAttacking());
        assertEquals(5, playerUseCase.pouch().count(Ammo.STONE));
    }

    @Test
    void outOfTheWaterItIsOver() {
        putPlayerInTheWater();

        playerUseCase.moveTo((col - 1) * TILE, playerUseCase.worldY());
        playerUseCase.update();

        assertFalse(playerUseCase.isSwimming());
    }

    @Test
    void aBulletFliesOverTheWater() {
        pondOnTheRight();
        BulletUseCase bulletUseCase = new BulletUseCase(game, 1, 0);
        playerUseCase.face(Direction.RIGHT);
        bulletUseCase.launchFrom(playerUseCase);

        for (int frame = 0; frame < 6; frame++) {
            bulletUseCase.update();
        }

        assertTrue(bulletUseCase.isAlive());
    }
}
