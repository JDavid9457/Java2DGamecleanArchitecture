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
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.MachineGun;
import domain.usecase.item.Pistol;
import domain.usecase.monster.GreenSlime;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.text.GameText;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** With a gun in hand Enter shoots bullets: the pistol once per press, the machine gun while held. */
class GunsTest {

    private static final int TILE = 48;
    private static final int WALL = 40;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), events);
    private final Player player = game.player();

    private int bulletsFlying() {
        int flying = 0;
        for (Entity shot : game.world().projectilesHere()) {
            if (shot != null && shot.isAlive()) {
                flying++;
            }
        }
        return flying;
    }

    private void pressEnter() {
        player.pressEnter();
        player.update();
    }

    @Test
    void thePistolShootsOneBulletPerPress() {
        player.equip(new Pistol(game.events()));
        player.pouch().add(Ammo.BULLET, 10);

        pressEnter();

        assertEquals(9, player.pouch().count(Ammo.BULLET));
        assertEquals(1, bulletsFlying());
    }

    @Test
    void holdingEnterWithThePistolDoesNotKeepShooting() {
        player.equip(new Pistol(game.events()));
        player.pouch().add(Ammo.BULLET, 10);
        input.held.add(GameAction.CONFIRM);

        pressEnter();
        for (int frame = 0; frame < 60; frame++) {
            player.update();
        }

        assertEquals(9, player.pouch().count(Ammo.BULLET));
    }

    @Test
    void theMachineGunKeepsShootingWhileEnterIsHeld() {
        player.equip(new MachineGun(game.events()));
        player.pouch().add(Ammo.BULLET, 100);
        input.held.add(GameAction.CONFIRM);

        for (int frame = 0; frame < 60; frame++) {
            player.update();
        }

        int shot = 100 - player.pouch().count(Ammo.BULLET);
        assertTrue(shot >= 8 && shot <= 12, "about ten a second, was " + shot);
    }

    @Test
    void withoutBulletsTheGunClicksAndThePlayerSwears() {
        player.equip(new Pistol(game.events()));

        pressEnter();

        assertEquals(0, bulletsFlying());
        assertFalse(player.isAttacking());
        assertTrue(GameText.NO_BULLETS_LINES.lines().contains(player.speech().line().orElse("")), "the player swears");
        assertTrue(events.sounds.contains(SoundId.DRY_FIRE));
    }

    @Test
    void aBulletHurtsAMonster() {
        GreenSlime slime = new GreenSlime(game);
        slime.moveTo(player.worldX() + 3 * TILE, player.worldY());
        game.world().monstersHere()[0] = slime;
        player.face(Direction.RIGHT);
        player.equip(new Pistol(game.events()));
        player.pouch().add(Ammo.BULLET, 1);
        int life = slime.life().current();

        pressEnter();
        Entity bullet = game.world().projectilesHere()[0];
        for (int frame = 0; frame < 20 && bullet.isAlive(); frame++) {
            bullet.update();
        }

        assertTrue(slime.life().current() < life);
    }

    @Test
    void aBulletStopsAtAWall() {
        int[][] layout = new int[120][120];
        int col = player.worldX() / TILE;
        int row = player.worldY() / TILE;
        layout[col + 2][row] = WALL;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        game.tileMap().setSolid(WALL, true);
        player.face(Direction.RIGHT);
        player.equip(new Pistol(game.events()));
        player.pouch().add(Ammo.BULLET, 1);

        pressEnter();
        Entity bullet = game.world().projectilesHere()[0];
        for (int frame = 0; frame < 10 && bullet.isAlive(); frame++) {
            bullet.update();
        }

        assertFalse(bullet.isAlive());
        assertTrue(bullet.worldX() < (col + 3) * TILE);
    }

    @Test
    void anAmmoBoxGivesThirtyBullets() {
        new AmmoBox(game.events()).pickUp(player);

        assertEquals(30, player.pouch().count(Ammo.BULLET));
    }
}
