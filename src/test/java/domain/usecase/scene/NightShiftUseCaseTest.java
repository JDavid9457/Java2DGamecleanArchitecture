package domain.usecase.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.monster.SoldierUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.villager.OldManUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** At night everyone but the zombies goes home, and zombies rise near the player. */
class NightShiftUseCaseTest {

    private static final int TILE = 48;
    private static final int NIGHT = 13 * 60; // from 8:00 to 21:00
    private static final int TO_MORNING = 12 * 60; // from 21:00 to 9:00

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final EntityUseCase[] monsters = game.world().monsters[GameMap.WORLD.ordinal()];
    private final EntityUseCase[] npcs = game.world().npcs[GameMap.WORLD.ordinal()];

    @BeforeEach
    void emptyWorld() {
        Arrays.fill(monsters, null);
        Arrays.fill(npcs, null);
        playerUseCase.moveTo(60 * TILE, 60 * TILE);
    }

    private <T extends EntityUseCase> T at(T who, int tilesAway) {
        who.moveTo(playerUseCase.worldX() + tilesAway * TILE, playerUseCase.worldY());
        return who;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.nightShift().update();
        }
    }

    private long zombiesUp() {
        return Arrays.stream(monsters).filter(ZombieUseCase.class::isInstance).count();
    }

    @Test
    void atNightSoldiersAndTheOldManGoHomeAndComeBackAtDawn() {
        SoldierUseCase soldierUseCase = at(new SoldierUseCase(game), 30);
        OldManUseCase oldManUseCase = at(new OldManUseCase(game), -25);
        monsters[3] = soldierUseCase;
        npcs[0] = oldManUseCase;

        game.clock().advance(NIGHT);
        frames(1);
        boolean gone = monsters[3] == null && npcs[0] == null;
        game.clock().advance(TO_MORNING);
        frames(1);

        assertTrue(gone);
        assertSame(soldierUseCase, monsters[3]);
        assertSame(oldManUseCase, npcs[0]);
    }

    @Test
    void nobodyVanishesInFrontOfThePlayer() {
        SoldierUseCase soldierUseCase = at(new SoldierUseCase(game), 3);
        monsters[0] = soldierUseCase;
        game.clock().advance(NIGHT);

        frames(1);

        assertSame(soldierUseCase, monsters[0]);
    }

    @Test
    void zombiesStayOutAtNight() {
        ZombieUseCase zombieUseCase = at(new ZombieUseCase(game), 30);
        monsters[0] = zombieUseCase;
        game.clock().advance(NIGHT);

        frames(1);

        assertSame(zombieUseCase, monsters[0]);
    }

    @Test
    void atNightZombiesRiseOutOfSightUpToAFew() {
        game.clock().advance(NIGHT);

        frames(NightShiftUseCase.RISE_EVERY_FRAMES * (NightShiftUseCase.MOST_RISEN + 3));

        assertEquals(NightShiftUseCase.MOST_RISEN, zombiesUp());
        Arrays.stream(monsters).filter(Objects::nonNull).forEach(zombieUseCase -> {
            int tilesX = Math.abs(zombieUseCase.worldX() - playerUseCase.worldX()) / TILE;
            int tilesY = Math.abs(zombieUseCase.worldY() - playerUseCase.worldY()) / TILE;
            assertTrue(tilesX > 10 || tilesY > 6, "out of sight: " + tilesX + ", " + tilesY);
            assertTrue(tilesX <= 13 && tilesY <= 13, "near: " + tilesX + ", " + tilesY);
        });
    }

    @Test
    void byDayNoZombieRises() {
        frames(NightShiftUseCase.RISE_EVERY_FRAMES * 3);

        assertEquals(0, zombiesUp());
    }

    @Test
    void atDawnTheRisenZombiesGoBackUnder() {
        game.clock().advance(NIGHT);
        frames(NightShiftUseCase.RISE_EVERY_FRAMES * 2);
        long atNight = zombiesUp();

        game.clock().advance(TO_MORNING);
        frames(1);

        assertEquals(2, atNight);
        assertEquals(0, zombiesUp());
    }

    @Test
    void aNewGameForgetsWhoWentHome() {
        monsters[0] = at(new SoldierUseCase(game), 30);
        game.clock().advance(NIGHT);
        frames(1);

        game.placeAllEntities();

        assertEquals(0, game.nightShift().awayCount());
    }
}
