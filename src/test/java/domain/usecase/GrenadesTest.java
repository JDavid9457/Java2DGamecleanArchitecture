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
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.FlamesUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.GrenadePackUseCase;
import domain.usecase.item.MolotovPackUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.SoldierUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.projectile.GrenadeUseCase;
import domain.usecase.projectile.MolotovUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Throwing grenades (E) and molotov cocktails (Q). */
class GrenadesTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final UiStateUseCase ui = new UiStateUseCase();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            ui, events);
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void facingRight() {
        ui.changeState(GameState.PLAY);
        playerUseCase.face(Direction.RIGHT);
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

    private <T extends EntityUseCase> T put(T monster, int slot, double tilesRight) {
        monster.moveTo((int) (playerUseCase.worldX() + tilesRight * TILE), playerUseCase.worldY());
        monster.stun(10_000);
        game.world().monstersHere()[slot] = monster;
        return monster;
    }

    @Test
    void aGrenadeBlowsUpAmongTheEnemiesAndNotBefore() {
        new GrenadePackUseCase(events).pickUp(playerUseCase);
        SoldierUseCase soldierUseCase = put(new SoldierUseCase(game), 0, 4.5);
        int life = playerUseCase.life().current();

        press(GameAction.THROW_GRENADE);
        frames(GrenadeUseCase.FUSE_FRAMES - 10);
        assertFalse(events.sounds.contains(SoundId.EXPLOSION));
        frames(15);

        assertTrue(events.sounds.contains(SoundId.EXPLOSION));
        assertTrue(soldierUseCase.isDying());
        assertEquals(life, playerUseCase.life().current());
        assertEquals(2, playerUseCase.pouch().count(Ammo.GRENADE));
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
        GrenadeUseCase grenadeUseCase = new GrenadeUseCase(game);
        grenadeUseCase.launchFrom(playerUseCase);
        int life = playerUseCase.life().current();
        playerUseCase.moveBy(4 * TILE, 0);

        for (int i = 0; i < GrenadeUseCase.FUSE_FRAMES; i++) {
            grenadeUseCase.update();
        }

        assertTrue(playerUseCase.life().current() < life);
        assertFalse(grenadeUseCase.isAlive());
    }

    @Test
    void thePlayersOwnRobotIsNotHurt() {
        RobotUseCase ally = put(new RobotUseCase(game), 0, 4);
        ally.takeOver();
        new GrenadePackUseCase(events).pickUp(playerUseCase);
        new MolotovPackUseCase(events).pickUp(playerUseCase);

        press(GameAction.THROW_GRENADE);
        frames(100);
        press(GameAction.THROW_MOLOTOV);
        frames(200);

        assertEquals(ally.life().max(), ally.life().current());
    }

    @Test
    void aMolotovBurnsWhoeverStaysInItsFire() {
        new MolotovPackUseCase(events).pickUp(playerUseCase);
        ZombieUseCase zombieUseCase = put(new ZombieUseCase(game), 0, 3);

        press(GameAction.THROW_MOLOTOV);
        frames(60);
        int afterAWhile = zombieUseCase.life().current();
        frames(120);

        assertTrue(afterAWhile < zombieUseCase.life().max());
        assertTrue(zombieUseCase.life().current() < afterAWhile || zombieUseCase.isDying());
        assertEquals(2, playerUseCase.pouch().count(Ammo.MOLOTOV));
    }

    private long fires() {
        return game.world().particles.stream().filter(FlamesUseCase.class::isInstance).count();
    }

    @Test
    void theFireBurnsThePlayerTooAndGoesOut() {
        FlamesUseCase.at(game, playerUseCase);
        int life = playerUseCase.life().current();

        frames(5);
        assertEquals(life - 1, playerUseCase.life().current());
        assertEquals(1, fires());

        playerUseCase.moveBy(6 * TILE, 0);
        frames(FlamesUseCase.BURNING_FRAMES);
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
        MolotovUseCase molotovUseCase = new MolotovUseCase(game);
        molotovUseCase.launchFrom(playerUseCase);

        while (molotovUseCase.isAlive()) {
            molotovUseCase.update();
        }

        assertEquals(0, fires());
        assertTrue(events.sounds.contains(SoundId.SPLASH));
    }

    @Test
    void theFireStaysOnItsMap() {
        FlamesUseCase.at(game, playerUseCase);

        game.world().goToMap(1);

        assertEquals(0, fires());
    }
}
