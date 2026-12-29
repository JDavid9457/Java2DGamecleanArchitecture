package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Flames;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.MolotovPack;
import domain.usecase.monster.Robot;
import domain.usecase.monster.Soldier;
import domain.usecase.monster.Zombie;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.projectile.Grenade;
import domain.usecase.projectile.Molotov;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Throwing grenades (E) and molotov cocktails (Q). */
class GrenadesTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final UiState ui = new UiState();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            ui, events);
    private final Player player = game.player();

    @BeforeEach
    void facingRight() {
        ui.changeState(GameState.PLAY);
        player.face(Direction.RIGHT);
        frames(40);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.updateWorld();
        }
    }

    private void press(GameAction key) {
        input.held.add(key);
        frames(1);
        input.held.remove(key);
    }

    private <T extends Entity> T put(T monster, int slot, double tilesRight) {
        monster.moveTo((int) (player.worldX() + tilesRight * TILE), player.worldY());
        monster.stun(10_000);
        game.world().monstersHere()[slot] = monster;
        return monster;
    }

    @Test
    void aGrenadeBlowsUpAmongTheEnemiesAndNotBefore() {
        new GrenadePack(events).pickUp(player);
        Soldier soldier = put(new Soldier(game), 0, 4.5);
        int life = player.life().current();

        press(GameAction.THROW_GRENADE);
        frames(Grenade.FUSE_FRAMES - 10);
        assertFalse(events.sounds.contains(SoundId.EXPLOSION));
        frames(15);

        assertTrue(events.sounds.contains(SoundId.EXPLOSION));
        assertTrue(soldier.isDying());
        assertEquals(life, player.life().current());
        assertEquals(2, player.pouch().count(Ammo.GRENADE));
    }

    @Test
    void withoutGrenadesNothingIsThrown() {
        press(GameAction.THROW_GRENADE);
        press(GameAction.THROW_MOLOTOV);

        frames(200);

        assertFalse(events.sounds.contains(SoundId.EXPLOSION));
        assertTrue(game.world().particles.isEmpty());
    }

    @Test
    void whoThrowsItAndStandsNextToItIsHurt() {
        Grenade grenade = new Grenade(game);
        grenade.launchFrom(player);
        int life = player.life().current();
        player.moveBy(4 * TILE, 0);

        for (int i = 0; i < Grenade.FUSE_FRAMES; i++) {
            grenade.update();
        }

        assertTrue(player.life().current() < life);
        assertFalse(grenade.isAlive());
    }

    @Test
    void thePlayersOwnRobotIsNotHurt() {
        Robot ally = put(new Robot(game), 0, 4);
        ally.takeOver();
        new GrenadePack(events).pickUp(player);
        new MolotovPack(events).pickUp(player);

        press(GameAction.THROW_GRENADE);
        frames(100);
        press(GameAction.THROW_MOLOTOV);
        frames(200);

        assertEquals(ally.life().max(), ally.life().current());
    }

    @Test
    void aMolotovBurnsWhoeverStaysInItsFire() {
        new MolotovPack(events).pickUp(player);
        Zombie zombie = put(new Zombie(game), 0, 3);

        press(GameAction.THROW_MOLOTOV);
        frames(60);
        int afterAWhile = zombie.life().current();
        frames(120);

        assertTrue(afterAWhile < zombie.life().max());
        assertTrue(zombie.life().current() < afterAWhile || zombie.isDying());
        assertEquals(2, player.pouch().count(Ammo.MOLOTOV));
    }

    private long fires() {
        return game.world().particles.stream().filter(Flames.class::isInstance).count();
    }

    @Test
    void theFireBurnsThePlayerTooAndGoesOut() {
        Flames.at(game, player);
        int life = player.life().current();

        frames(5);
        assertEquals(life - 1, player.life().current());
        assertEquals(1, fires());

        player.moveBy(6 * TILE, 0);
        frames(Flames.BURNING_FRAMES);
        assertEquals(0, fires());
    }

    @Test
    void onWaterThereIsNoFire() {
        int[][] sea = new int[120][120];
        for (int[] column : sea) {
            java.util.Arrays.fill(column, 12);
        }
        game.tileMap().setSolid(12, true);
        game.tileMap().setWater(12, true);
        game.tileMap().setLayout(game.world().currentMap(), sea);
        Molotov molotov = new Molotov(game);
        molotov.launchFrom(player);

        while (molotov.isAlive()) {
            molotov.update();
        }

        assertEquals(0, fires());
        assertTrue(events.sounds.contains(SoundId.SPLASH));
    }

    @Test
    void theFireStaysOnItsMap() {
        Flames.at(game, player);

        game.world().goToMap(1);

        assertEquals(0, fires());
    }
}
