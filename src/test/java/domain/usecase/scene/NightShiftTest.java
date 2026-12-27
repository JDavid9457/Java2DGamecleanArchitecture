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
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.OldMan;
import domain.usecase.entity.Player;
import domain.usecase.monster.Soldier;
import domain.usecase.monster.Zombie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** At night everyone but the zombies goes home, and zombies rise near the player. */
class NightShiftTest {

    private static final int TILE = 48;
    private static final int NIGHT = 13 * 60; // from 8:00 to 21:00
    private static final int TO_MORNING = 12 * 60; // from 21:00 to 9:00

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Entity[] monsters = game.world().monsters[GameMap.WORLD.ordinal()];
    private final Entity[] npcs = game.world().npcs[GameMap.WORLD.ordinal()];

    @BeforeEach
    void emptyWorld() {
        Arrays.fill(monsters, null);
        Arrays.fill(npcs, null);
        player.worldX = 60 * TILE;
        player.worldY = 60 * TILE;
    }

    private <T extends Entity> T at(T who, int tilesAway) {
        who.worldX = player.worldX + tilesAway * TILE;
        who.worldY = player.worldY;
        return who;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.nightShift().update();
        }
    }

    private long zombiesUp() {
        return Arrays.stream(monsters).filter(Zombie.class::isInstance).count();
    }

    @Test
    void atNightSoldiersAndTheOldManGoHomeAndComeBackAtDawn() {
        Soldier soldier = at(new Soldier(game), 30);
        OldMan oldMan = at(new OldMan(game), -25);
        monsters[3] = soldier;
        npcs[0] = oldMan;

        game.clock().advance(NIGHT);
        frames(1);
        boolean gone = monsters[3] == null && npcs[0] == null;
        game.clock().advance(TO_MORNING);
        frames(1);

        assertTrue(gone);
        assertSame(soldier, monsters[3]);
        assertSame(oldMan, npcs[0]);
    }

    @Test
    void nobodyVanishesInFrontOfThePlayer() {
        Soldier soldier = at(new Soldier(game), 3);
        monsters[0] = soldier;
        game.clock().advance(NIGHT);

        frames(1);

        assertSame(soldier, monsters[0]);
    }

    @Test
    void zombiesStayOutAtNight() {
        Zombie zombie = at(new Zombie(game), 30);
        monsters[0] = zombie;
        game.clock().advance(NIGHT);

        frames(1);

        assertSame(zombie, monsters[0]);
    }

    @Test
    void atNightZombiesRiseOutOfSightUpToAFew() {
        game.clock().advance(NIGHT);

        frames(NightShift.RISE_EVERY_FRAMES * (NightShift.MOST_RISEN + 3));

        assertEquals(NightShift.MOST_RISEN, zombiesUp());
        Arrays.stream(monsters).filter(Objects::nonNull).forEach(zombie -> {
            int tilesX = Math.abs(zombie.worldX - player.worldX) / TILE;
            int tilesY = Math.abs(zombie.worldY - player.worldY) / TILE;
            assertTrue(tilesX > 10 || tilesY > 6, "out of sight: " + tilesX + ", " + tilesY);
            assertTrue(tilesX <= 13 && tilesY <= 13, "near: " + tilesX + ", " + tilesY);
        });
    }

    @Test
    void byDayNoZombieRises() {
        frames(NightShift.RISE_EVERY_FRAMES * 3);

        assertEquals(0, zombiesUp());
    }

    @Test
    void atDawnTheRisenZombiesGoBackUnder() {
        game.clock().advance(NIGHT);
        frames(NightShift.RISE_EVERY_FRAMES * 2);
        long atNight = zombiesUp();

        game.clock().advance(TO_MORNING);
        frames(1);

        assertEquals(2, atNight);
        assertEquals(0, zombiesUp());
    }

    @Test
    void aNewGameForgetsWhoWentHome() {
        monsters[0] = at(new Soldier(game), 30);
        game.clock().advance(NIGHT);
        frames(1);

        game.placeAllEntities();

        assertEquals(0, game.nightShift().awayCount());
    }
}
