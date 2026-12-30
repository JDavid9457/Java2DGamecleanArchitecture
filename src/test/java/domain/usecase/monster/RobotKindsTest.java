package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Gun;
import domain.usecase.item.MachineGun;
import domain.usecase.projectile.Missile;

/** Each model of robot has its own way; and the gun of a fallen soldier can be taken. */
class RobotKindsTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    @BeforeEach
    void nobodyElse() {
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().objectsHere(), null);
    }

    private <T extends Monster> T put(int slot, T monster, int tilesAway) {
        monster.moveTo(player.worldX() + tilesAway * TILE, player.worldY());
        monster.face(Direction.LEFT);
        game.world().monstersHere()[slot] = monster;
        return monster;
    }

    private long shots() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).count();
    }

    @ParameterizedTest
    @EnumSource(RobotKind.class)
    void hackedItIsStrongerAndKeepsItsModel(RobotKind kind) {
        Robot robot = kind.build(game);
        int before = robot.life().max();

        robot.takeOver();

        assertEquals(kind, robot.kind());
        assertTrue(robot.isOnPlayersSide());
        assertTrue(robot.life().max() > before);
        assertEquals(kind, RobotKind.named(kind.name()));
        assertEquals(RobotKind.GUARD, RobotKind.named(""), "older saves do not say it");
    }

    @Test
    void theWarRobotWarnsStandsStillAndThenFiresAVolley() {
        WarRobot robot = put(0, new WarRobot(game), 5);

        assertTrue(robot.shoot());
        for (int frame = 1; frame < WarRobot.WARNING_FRAMES; frame++) {
            robot.setAction();
            assertEquals(0, shots(), "not yet: there is time to step aside");
        }
        for (int frame = 0; frame < WarRobot.VOLLEY * WarRobot.SHOT_FRAMES; frame++) {
            robot.setAction();
        }

        assertEquals(WarRobot.VOLLEY, shots());
        assertFalse(robot.shoot(), "the cannons have to cool down");
    }

    @Test
    void knockedOutTheWarRobotDoesNotFire() {
        WarRobot robot = put(0, new WarRobot(game), 5);
        robot.shoot();

        robot.stun(60);

        assertFalse(robot.isFiring());
    }

    @Test
    void theDroneCallsTheRobotsAround() {
        DroneRobot drone = put(0, new DroneRobot(game), 4);
        Robot near = put(1, new Robot(game), 7);
        near.face(Direction.RIGHT);
        Robot far = put(2, new Robot(game), 30);

        drone.setAction();

        assertTrue(((HunterBrain) near.brain()).isChasing());
        assertFalse(((HunterBrain) far.brain()).isChasing());
    }

    @Test
    void theMedicMendsItsSideAndHurtsNobody() {
        MedicRobot medic = put(0, new MedicRobot(game), 12);
        Robot damaged = put(1, new Robot(game), 13);
        damaged.life().drain(4);
        int life = damaged.life().current();

        for (int frame = 0; frame <= MedicRobot.MEND_EVERY; frame++) {
            medic.setAction();
        }

        assertTrue(damaged.life().current() > life);
        assertFalse(medic.isArmed());
        int before = player.life().current();
        player.combat().takeHit(medic);
        assertEquals(before, player.life().current());
    }

    @Test
    void onThePlayersSideTheMedicHealsThem() {
        MedicRobot medic = put(0, new MedicRobot(game), 1);
        medic.takeOver();
        player.life().drain(3);
        int before = player.life().current();

        for (int frame = 0; frame <= MedicRobot.HEAL_EVERY; frame++) {
            medic.setAction();
        }

        assertTrue(player.life().current() > before);
    }

    @Test
    void theSapperReachesOnlyWhoIsCloseAndWorksFaster() {
        SapperRobot robot = put(0, new SapperRobot(game), 1);

        assertTrue(robot.isArmed());
        assertTrue(robot.reachTiles() < 2);
        assertTrue(robot.workPower() > new Robot(game).workPower());
        assertTrue(new FactoryRobot(game).workPower() > robot.workPower());
    }

    @Test
    void theForkliftWarnsAndThenChargesInAStraightLine() {
        FactoryRobot robot = put(0, new FactoryRobot(game), 5);
        int start = robot.worldX();

        assertTrue(robot.shoot());
        for (int frame = 1; frame < FactoryRobot.WARNING_FRAMES; frame++) {
            robot.update();
        }
        assertEquals(start, robot.worldX(), "not yet: there is time to step aside");
        for (int frame = 0; frame < 20; frame++) {
            robot.update();
        }

        assertTrue(robot.worldX() < start - TILE, "it goes the way it was aiming");
        assertEquals(Direction.LEFT, robot.direction());
    }

    @Test
    void theForkliftIsKnockedOutIfItCrashes() {
        FactoryRobot robot = put(0, new FactoryRobot(game), 4);
        put(1, new Robot(game), 2);
        robot.shoot();

        for (int frame = 0; frame < FactoryRobot.WARNING_FRAMES + FactoryRobot.CHARGE_FRAMES && !robot.isDazed(); frame++) {
            robot.update();
        }

        assertTrue(robot.isDazed());
        assertFalse(robot.isFiring());
    }

    private Missile missileOf(MissileRobot robot) {
        robot.shoot();
        for (int frame = 0; frame < MissileRobot.WARNING_FRAMES; frame++) {
            assertEquals(0, shots(), "not yet");
            robot.setAction();
        }
        return (Missile) Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).findFirst().orElseThrow();
    }

    private void fly(Missile missile) {
        for (int frame = 0; frame < 200 && missile.isAlive(); frame++) {
            missile.update();
        }
        assertFalse(missile.isAlive());
    }

    @Test
    void theMissileBlowsUpOnThePlayer() {
        Missile missile = missileOf(put(0, new MissileRobot(game, RobotKind.MISSILE), 4));
        int before = player.life().current();

        fly(missile);

        assertTrue(player.life().current() < before);
    }

    @Test
    void theMissileOfAnAllyHurtsNeitherThePlayerNorTheirRobots() {
        MissileRobot robot = put(0, new MissileRobot(game, RobotKind.MISSILE), 1);
        robot.takeOver();
        Robot friend = put(1, new Robot(game), -2);
        friend.takeOver();
        int life = player.life().current();
        int friendLife = friend.life().current();

        fly(missileOf(robot));

        assertEquals(life, player.life().current());
        assertEquals(friendLife, friend.life().current());
    }

    @Test
    void theDesignWithTheTubesOverItsHeadFiresTwoInARow() {
        MissileRobot robot = put(0, new MissileRobot(game, RobotKind.ROCKET), 6);
        missileOf(robot);

        for (int frame = 0; frame < MissileRobot.SECOND_FRAMES; frame++) {
            robot.setAction();
        }

        assertEquals(2, shots());
        assertFalse(robot.isFiring());
    }

    @Test
    void onlyWhileItIsRepairedItSaysHowMuchIsDone() {
        Robot robot = put(0, new Robot(game), 1);
        robot.takeOver();
        assertTrue(robot.repairProgress().isEmpty());
        robot.life().drain(robot.life().max() / 2);

        robot.obey(HackOrder.REPAIR);
        double before = robot.repairProgress().orElseThrow();
        for (int frame = 0; frame < 60; frame++) {
            robot.setAction();
        }

        assertTrue(robot.repairProgress().orElseThrow() > before);
        for (int frame = 0; frame < 3000; frame++) {
            robot.setAction();
        }
        assertTrue(robot.repairProgress().isEmpty(), "it is whole again");
    }

    private Gun gunOf(Soldier soldier) {
        put(0, soldier, 6);
        soldier.startDying();
        for (int frame = 0; frame < 40; frame++) {
            soldier.updateDying();
        }
        return (Gun) Arrays.stream(game.world().objectsHere()).filter(Gun.class::isInstance).findFirst().orElseThrow();
    }

    @Test
    void theGunOfAFallenSoldierIsTaken() {
        Gun gun = gunOf(new Soldier(game));

        assertEquals(ItemId.MACHINE_GUN, gun.id());
        assertTrue(gun.pickUp(player));
        assertTrue(player.inventory().items().contains(gun));
    }

    @Test
    void theRecruitCarriesAPistol() {
        assertEquals(ItemId.PISTOL, gunOf(new Recruit(game)).id());
    }

    @Test
    void whoeverHasOneTakesOnlyTheBullets() {
        MachineGun own = new MachineGun(game.events());
        player.inventory().add(own);
        Gun gun = gunOf(new Soldier(game));
        int things = player.inventory().size();

        gun.pickUp(player);

        assertEquals(things, player.inventory().size());
        assertEquals(1, own.amount());
        assertEquals(Gun.LEFT_IN_IT, player.pouch().count(Ammo.BULLET));
    }
}
