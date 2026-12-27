package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.character.BodyPart;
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
import domain.usecase.item.NormalSword;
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
    private Impact fromTheLeft(int lower, boolean severs) {
        return new Impact(Direction.RIGHT, zombie.worldX() - TILE, zombie.worldY() + lower, severs);
    }

    private void tearOff(int lower) {
        zombie.struck(fromTheLeft(lower, true), ENOUGH);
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
        zombie.struck(fromTheLeft(HIGH, false), ENOUGH);

        assertTrue(zombie.has(BodyPart.HEAD));
        assertFalse(zombie.life().isEmpty());
    }

    @Test
    void aHeadshotInCombatKillsItOnceAndGivesItsExperience() {
        game.world().monstersHere()[0] = zombie;
        int before = player.progress().experience().exp();

        player.combat().damageMonster(0, new PlayerCombat.Hit(ENOUGH, 2, fromTheLeft(HIGH, true)));

        assertTrue(zombie.isDying());
        assertEquals(before + zombie.exp(), player.progress().experience().exp());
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
    void theAxeCutsAndTheSwordDoesNot() {
        assertTrue(new Axe(game.events()).severs());
        assertFalse(new NormalSword(game.events()).severs());
    }
}
