package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import domain.model.character.BodyPart;
import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.PlayerCombatUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.SeveredPartUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.ChainsawUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.projectile.BulletUseCase;

/** Bullets and blades tear parts off the zombie, and each part it loses changes what it can do. */
class DismemberTest {

    private static final int TILE = 48;
    private static final int HIGH = -20;
    private static final int LEVEL = 0;
    private static final int LOW = 20;
    private static final int ENOUGH = 100;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final ZombieUseCase zombieUseCase = new ZombieUseCase(game);

    DismemberTest() {
        zombieUseCase.moveTo(playerUseCase.worldX() + 3 * TILE, playerUseCase.worldY());
        zombieUseCase.face(Direction.DOWN);
    }

    // A hit that comes from the left, that many pixels lower than the zombie
    private ImpactUseCase fromTheLeft(int lower, Edge edge) {
        return new ImpactUseCase(Direction.RIGHT, zombieUseCase.worldX() - TILE, zombieUseCase.worldY() + lower, edge);
    }

    private void tearOff(int lower) {
        zombieUseCase.struck(fromTheLeft(lower, Edge.CUTTING), ENOUGH);
    }

    private int biteNow() {
        zombieUseCase.setAction();
        return zombieUseCase.attack();
    }

    private int pixelsWalkedIn(int frames) {
        int from = zombieUseCase.worldX();
        for (int i = 0; i < frames; i++) {
            zombieUseCase.update();
        }
        return Math.abs(zombieUseCase.worldX() - from);
    }

    private void dieFully() {
        zombieUseCase.startDying();
        for (int i = 0; i < 1000 && zombieUseCase.isDying(); i++) {
            zombieUseCase.updateDying();
            if (!zombieUseCase.isAlive()) {
                return;
            }
        }
    }

    @Test
    void eachArmItLosesMakesItsBiteWeaker() {
        int whole = biteNow();

        tearOff(LEVEL);
        zombieUseCase.face(Direction.DOWN);
        int oneArm = biteNow();
        zombieUseCase.face(Direction.DOWN);
        tearOff(LEVEL);

        assertTrue(oneArm < whole);
        assertEquals(1, biteNow());
        assertFalse(zombieUseCase.has(BodyPart.LEFT_ARM));
        assertFalse(zombieUseCase.has(BodyPart.RIGHT_ARM));
    }

    @Test
    void withoutLegsItCrawlsAtHalfThePace() {
        int walking = pixelsWalkedIn(20);

        tearOff(LOW);

        assertTrue(zombieUseCase.isCrawling());
        assertEquals(walking / 2, pixelsWalkedIn(20));
    }

    @Test
    void withoutItsHeadItDiesAndDoesNotGetUp() {
        tearOff(HIGH);

        assertTrue(zombieUseCase.life().isEmpty());
        dieFully();
        assertFalse(zombieUseCase.isAlive());
        assertFalse(zombieUseCase.hasGotUp());
    }

    @Test
    void withoutItsLegsItStillGetsUpOnceAndGoesOnCrawling() {
        tearOff(LOW);

        dieFully();

        assertTrue(zombieUseCase.hasGotUp());
        assertTrue(zombieUseCase.isCrawling());
    }

    @Test
    void aHitThatDoesNotCutOnlyHurts() {
        zombieUseCase.struck(fromTheLeft(HIGH, Edge.BLUNT), ENOUGH);

        assertTrue(zombieUseCase.has(BodyPart.HEAD));
        assertFalse(zombieUseCase.life().isEmpty());
    }

    @Test
    void aHeadshotInCombatKillsItOnceAndGivesItsExperience() {
        game.world().monstersHere()[0] = zombieUseCase;
        int before = playerUseCase.growth().progress().experience().exp();

        playerUseCase.combat().damageMonster(0, new PlayerCombatUseCase.Hit(ENOUGH, 2, fromTheLeft(HIGH,
                Edge.CUTTING)));

        assertTrue(zombieUseCase.isDying());
        assertEquals(before + zombieUseCase.exp(), playerUseCase.growth().progress().experience().exp());
    }

    @Test
    void aBulletThatFliesLowTakesItsLegs() {
        game.world().monstersHere()[0] = zombieUseCase;
        playerUseCase.face(Direction.RIGHT);
        playerUseCase.moveTo(zombieUseCase.worldX() - 2 * TILE, zombieUseCase.worldY() + LOW);
        BulletUseCase bulletUseCase = new BulletUseCase(game, ENOUGH, 1);

        bulletUseCase.launchFrom(playerUseCase);
        for (int i = 0; i < 30 && bulletUseCase.isAlive(); i++) {
            bulletUseCase.update();
        }

        assertFalse(zombieUseCase.has(BodyPart.LEGS));
        assertTrue(zombieUseCase.has(BodyPart.HEAD));
    }

    @Test
    void theLostPartFliesTheWayOfTheHitAndDisappearsAfterAWhile() {
        tearOff(LOW);
        EntityUseCase legs = game.world().particles.stream().filter(SeveredPartUseCase.class::isInstance).findFirst()
                .orElseThrow();

        for (int i = 0; i < 60; i++) {
            legs.update();
        }
        assertTrue(legs.worldX() > zombieUseCase.worldX());
        assertTrue(legs.isAlive());

        for (int i = 0; i < 600; i++) {
            legs.update();
        }
        assertFalse(legs.isAlive());
    }

    @Test
    void theLostPartStaysBehindWhenThePlayerLeavesTheMap() {
        tearOff(LOW);
        EntityUseCase legs = game.world().particles.stream().filter(SeveredPartUseCase.class::isInstance).findFirst()
                .orElseThrow();

        game.world().goToMap(1);
        legs.update();

        assertFalse(legs.isAlive());
    }

    @Test
    void theLostPartIsDrawnUnderWhoeverStandsOnIt() {
        game.world().monstersHere()[0] = zombieUseCase;
        tearOff(LOW);

        List<WorldObjectUseCase> drawn = game.world().entitiesToDraw(playerUseCase);
        int legs = IntStream.range(0, drawn.size()).filter(i -> drawn.get(i) instanceof SeveredPartUseCase).findFirst()
                .orElseThrow();

        assertTrue(legs < drawn.indexOf(zombieUseCase));
    }

    // At the first level the pistol hits with 3 and the machine gun with 2
    @ParameterizedTest(name = "with attack {0}, {2} shots {1} pixels lower")
    @CsvSource({ "3, -20, 3", "3, 0, 2", "3, 20, 2", "2, -20, 4", "2, 0, 3", "2, 20, 3" })
    void thePistolNeedsFewerShotsThanTheMachineGun(int attack, int lower, int shots) {
        int fired = 0;
        while (Stream.of(BodyPart.values()).allMatch(zombieUseCase::has)) {
            zombieUseCase.struck(fromTheLeft(lower, Edge.CUTTING), attack);
            fired++;
        }

        assertEquals(shots, fired);
    }

    // Hits needed at the first level, when the sword and the pickaxe hit with 1
    @ParameterizedTest(name = "{0}: {2} hits {1} pixels lower")
    @CsvSource({ "SWORD, -20, 4", "SWORD, 0, 3", "SWORD, 20, 5", "SPIKE, -20, 3", "SPIKE, 0, 5", "SPIKE, 20, 5" })
    void theSwordIsBestForArmsAndThePickaxeForHeads(Edge edge, int lower, int hits) {
        int given = 0;
        while (Stream.of(BodyPart.values()).allMatch(zombieUseCase::has)) {
            zombieUseCase.struck(fromTheLeft(lower, edge), 1);
            given++;
        }

        assertEquals(hits, given);
    }

    // Swinging for real: the player stands to its left, a bit higher, level or lower
    @ParameterizedTest(name = "{0} pixels lower, it loses {1}")
    @CsvSource({ "-20, HEAD", "0, RIGHT_ARM", "20, LEGS" })
    void aSwingOfTheSwordReachesThePartInItsLine(int lower, BodyPart expected) {
        game.world().monstersHere()[0] = zombieUseCase;
        for (int swing = 0; swing < 10 && zombieUseCase.has(expected); swing++) {
            zombieUseCase.moveTo(playerUseCase.worldX() + TILE - 8, playerUseCase.worldY() - lower);
            zombieUseCase.face(Direction.DOWN);
            zombieUseCase.endInvincibility();
            playerUseCase.face(Direction.RIGHT);
            playerUseCase.pressEnter();
            for (int frame = 0; frame < 60; frame++) {
                playerUseCase.update();
            }
        }

        assertFalse(zombieUseCase.has(expected));
    }

    @Test
    void everyWeaponHasItsEdge() {
        assertEquals(Edge.CUTTING, new AxeUseCase(game.events()).edge());
        assertEquals(Edge.CUTTING, new ChainsawUseCase(game.events()).edge());
        assertEquals(Edge.SWORD, new NormalSwordUseCase(game.events()).edge());
        assertEquals(Edge.SPIKE, new PickaxeUseCase(game.events()).edge());
    }
}
