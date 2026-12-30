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
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Impact;
import domain.usecase.entity.Player;
import domain.usecase.entity.PlayerCombat;
import domain.usecase.entity.SeveredPart;
import domain.usecase.item.Axe;
import domain.usecase.item.Chainsaw;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Pickaxe;
import domain.usecase.object.WorldObject;
import domain.usecase.projectile.Bullet;

/** Bullets and blades tear parts off the zombie, and each part it loses changes what it can do. */
class DismemberTest {

    private static final int TILE = 48;
    private static final int HIGH = -20;
    private static final int LEVEL = 0;
    private static final int LOW = 20;
    private static final int ENOUGH = 100;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Zombie zombie = new Zombie(game);

    DismemberTest() {
        zombie.moveTo(player.worldX() + 3 * TILE, player.worldY());
        zombie.face(Direction.DOWN);
    }

    // A hit that comes from the left, that many pixels lower than the zombie
    private Impact fromTheLeft(int lower, Edge edge) {
        return new Impact(Direction.RIGHT, zombie.worldX() - TILE, zombie.worldY() + lower, edge);
    }

    private void tearOff(int lower) {
        zombie.struck(fromTheLeft(lower, Edge.CUTTING), ENOUGH);
    }

    private int biteNow() {
        zombie.setAction();
        return zombie.attack();
    }

    private int pixelsWalkedIn(int frames) {
        int from = zombie.worldX();
        for (int i = 0; i < frames; i++) {
            zombie.update();
        }
        return Math.abs(zombie.worldX() - from);
    }

    private void dieFully() {
        zombie.startDying();
        for (int i = 0; i < 1000 && zombie.isDying(); i++) {
            zombie.updateDying();
            if (!zombie.isAlive()) {
                return;
            }
        }
    }

    @Test
    void eachArmItLosesMakesItsBiteWeaker() {
        int whole = biteNow();

        tearOff(LEVEL);
        zombie.face(Direction.DOWN);
        int oneArm = biteNow();
        zombie.face(Direction.DOWN);
        tearOff(LEVEL);

        assertTrue(oneArm < whole);
        assertEquals(1, biteNow());
        assertFalse(zombie.has(BodyPart.LEFT_ARM));
        assertFalse(zombie.has(BodyPart.RIGHT_ARM));
    }

    @Test
    void withoutLegsItCrawlsAtHalfThePace() {
        int walking = pixelsWalkedIn(20);

        tearOff(LOW);

        assertTrue(zombie.isCrawling());
        assertEquals(walking / 2, pixelsWalkedIn(20));
    }

    @Test
    void withoutItsHeadItDiesAndDoesNotGetUp() {
        tearOff(HIGH);

        assertTrue(zombie.life().isEmpty());
        dieFully();
        assertFalse(zombie.isAlive());
        assertFalse(zombie.hasGotUp());
    }

    @Test
    void withoutItsLegsItStillGetsUpOnceAndGoesOnCrawling() {
        tearOff(LOW);

        dieFully();

        assertTrue(zombie.hasGotUp());
        assertTrue(zombie.isCrawling());
    }

    @Test
    void aHitThatDoesNotCutOnlyHurts() {
        zombie.struck(fromTheLeft(HIGH, Edge.BLUNT), ENOUGH);

        assertTrue(zombie.has(BodyPart.HEAD));
        assertFalse(zombie.life().isEmpty());
    }

    @Test
    void aHeadshotInCombatKillsItOnceAndGivesItsExperience() {
        game.world().monstersHere()[0] = zombie;
        int before = player.growth().progress().experience().exp();

        player.combat().damageMonster(0, new PlayerCombat.Hit(ENOUGH, 2, fromTheLeft(HIGH, Edge.CUTTING)));

        assertTrue(zombie.isDying());
        assertEquals(before + zombie.exp(), player.growth().progress().experience().exp());
    }

    @Test
    void aBulletThatFliesLowTakesItsLegs() {
        game.world().monstersHere()[0] = zombie;
        player.face(Direction.RIGHT);
        player.moveTo(zombie.worldX() - 2 * TILE, zombie.worldY() + LOW);
        Bullet bullet = new Bullet(game, ENOUGH, 1);

        bullet.launchFrom(player);
        for (int i = 0; i < 30 && bullet.isAlive(); i++) {
            bullet.update();
        }

        assertFalse(zombie.has(BodyPart.LEGS));
        assertTrue(zombie.has(BodyPart.HEAD));
    }

    @Test
    void theLostPartFliesTheWayOfTheHitAndDisappearsAfterAWhile() {
        tearOff(LOW);
        Entity legs = game.world().particles.stream().filter(SeveredPart.class::isInstance).findFirst().orElseThrow();

        for (int i = 0; i < 60; i++) {
            legs.update();
        }
        assertTrue(legs.worldX() > zombie.worldX());
        assertTrue(legs.isAlive());

        for (int i = 0; i < 600; i++) {
            legs.update();
        }
        assertFalse(legs.isAlive());
    }

    @Test
    void theLostPartStaysBehindWhenThePlayerLeavesTheMap() {
        tearOff(LOW);
        Entity legs = game.world().particles.stream().filter(SeveredPart.class::isInstance).findFirst().orElseThrow();

        game.world().goToMap(1);
        legs.update();

        assertFalse(legs.isAlive());
    }

    @Test
    void theLostPartIsDrawnUnderWhoeverStandsOnIt() {
        game.world().monstersHere()[0] = zombie;
        tearOff(LOW);

        List<WorldObject> drawn = game.world().entitiesToDraw(player);
        int legs = IntStream.range(0, drawn.size()).filter(i -> drawn.get(i) instanceof SeveredPart).findFirst()
                .orElseThrow();

        assertTrue(legs < drawn.indexOf(zombie));
    }

    // At the first level the pistol hits with 3 and the machine gun with 2
    @ParameterizedTest(name = "with attack {0}, {2} shots {1} pixels lower")
    @CsvSource({ "3, -20, 3", "3, 0, 2", "3, 20, 2", "2, -20, 4", "2, 0, 3", "2, 20, 3" })
    void thePistolNeedsFewerShotsThanTheMachineGun(int attack, int lower, int shots) {
        int fired = 0;
        while (Stream.of(BodyPart.values()).allMatch(zombie::has)) {
            zombie.struck(fromTheLeft(lower, Edge.CUTTING), attack);
            fired++;
        }

        assertEquals(shots, fired);
    }

    // Hits needed at the first level, when the sword and the pickaxe hit with 1
    @ParameterizedTest(name = "{0}: {2} hits {1} pixels lower")
    @CsvSource({ "SWORD, -20, 4", "SWORD, 0, 3", "SWORD, 20, 5", "SPIKE, -20, 3", "SPIKE, 0, 5", "SPIKE, 20, 5" })
    void theSwordIsBestForArmsAndThePickaxeForHeads(Edge edge, int lower, int hits) {
        int given = 0;
        while (Stream.of(BodyPart.values()).allMatch(zombie::has)) {
            zombie.struck(fromTheLeft(lower, edge), 1);
            given++;
        }

        assertEquals(hits, given);
    }

    // Swinging for real: the player stands to its left, a bit higher, level or lower
    @ParameterizedTest(name = "{0} pixels lower, it loses {1}")
    @CsvSource({ "-20, HEAD", "0, RIGHT_ARM", "20, LEGS" })
    void aSwingOfTheSwordReachesThePartInItsLine(int lower, BodyPart expected) {
        game.world().monstersHere()[0] = zombie;
        for (int swing = 0; swing < 10 && zombie.has(expected); swing++) {
            zombie.moveTo(player.worldX() + TILE - 8, player.worldY() - lower);
            zombie.face(Direction.DOWN);
            zombie.endInvincibility();
            player.face(Direction.RIGHT);
            player.pressEnter();
            for (int frame = 0; frame < 60; frame++) {
                player.update();
            }
        }

        assertFalse(zombie.has(expected));
    }

    @Test
    void everyWeaponHasItsEdge() {
        assertEquals(Edge.CUTTING, new Axe(game.events()).edge());
        assertEquals(Edge.CUTTING, new Chainsaw(game.events()).edge());
        assertEquals(Edge.SWORD, new NormalSword(game.events()).edge());
        assertEquals(Edge.SPIKE, new Pickaxe(game.events()).edge());
    }
}
