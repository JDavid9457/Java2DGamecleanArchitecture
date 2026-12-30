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
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.monster.GreenSlimeUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** With a gun in hand Enter shoots bullets: the pistol once per press, the machine gun while held. */
class GunsTest {

    private static final int TILE = 48;
    private static final int WALL = 40;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();

    private int bulletsFlying() {
        int flying = 0;
        for (EntityUseCase shot : game.world().projectilesHere()) {
            if (shot != null && shot.isAlive()) {
                flying++;
            }
        }
        return flying;
    }

    private void pressEnter() {
        playerUseCase.pressEnter();
        playerUseCase.update();
    }

    @Test
    void thePistolShootsOneBulletPerPress() {
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, 10);

        pressEnter();

        assertEquals(9, playerUseCase.pouch().count(Ammo.BULLET));
        assertEquals(1, bulletsFlying());
    }

    @Test
    void holdingEnterWithThePistolDoesNotKeepShooting() {
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, 10);
        input.held.add(GameAction.CONFIRM);

        pressEnter();
        for (int frame = 0; frame < 60; frame++) {
            playerUseCase.update();
        }

        assertEquals(9, playerUseCase.pouch().count(Ammo.BULLET));
    }

    @Test
    void theMachineGunKeepsShootingWhileEnterIsHeld() {
        playerUseCase.equip(new MachineGunUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, 100);
        input.held.add(GameAction.CONFIRM);

        for (int frame = 0; frame < 60; frame++) {
            playerUseCase.update();
        }

        int shot = 100 - playerUseCase.pouch().count(Ammo.BULLET);
        assertTrue(shot >= 8 && shot <= 12, "about ten a second, was " + shot);
    }

    @Test
    void withoutBulletsTheGunClicksAndThePlayerSwears() {
        playerUseCase.equip(new PistolUseCase(game.events()));

        pressEnter();

        assertEquals(0, bulletsFlying());
        assertFalse(playerUseCase.isAttacking());
        assertTrue(GameText.NO_BULLETS_LINES.lines().contains(playerUseCase.speech().line().orElse("")),
                "the player swears");
        assertTrue(events.sounds.contains(SoundId.DRY_FIRE));
    }

    @Test
    void aBulletHurtsAMonster() {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.moveTo(playerUseCase.worldX() + 3 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = slime;
        playerUseCase.face(Direction.RIGHT);
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, 1);
        int life = slime.life().current();

        pressEnter();
        EntityUseCase bullet = game.world().projectilesHere()[0];
        for (int frame = 0; frame < 20 && bullet.isAlive(); frame++) {
            bullet.update();
        }

        assertTrue(slime.life().current() < life);
    }

    @Test
    void aBulletStopsAtAWall() {
        int[][] layout = new int[120][120];
        int col = playerUseCase.worldX() / TILE;
        int row = playerUseCase.worldY() / TILE;
        layout[col + 2][row] = WALL;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        game.tileMap().setSolid(WALL, true);
        playerUseCase.face(Direction.RIGHT);
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, 1);

        pressEnter();
        EntityUseCase bullet = game.world().projectilesHere()[0];
        for (int frame = 0; frame < 10 && bullet.isAlive(); frame++) {
            bullet.update();
        }

        assertFalse(bullet.isAlive());
        assertTrue(bullet.worldX() < (col + 3) * TILE);
    }

    @Test
    void anAmmoBoxGivesThirtyBullets() {
        new AmmoBoxUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(30, playerUseCase.pouch().count(Ammo.BULLET));
    }
}
