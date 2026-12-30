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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.projectile.MissileUseCase;

/** Each model of robot has its own way; and the gun of a fallen soldier can be taken. */
class RobotKindsTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void nobodyElse() {
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().objectsHere(), null);
    }

    private <T extends MonsterUseCase> T put(int slot, T monster, int tilesAway) {
        monster.moveTo(playerUseCase.worldX() + tilesAway * TILE, playerUseCase.worldY());
        monster.face(Direction.LEFT);
        game.world().monstersHere()[slot] = monster;
        return monster;
    }

    private long shots() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).count();
    }

    @ParameterizedTest
    @EnumSource(RobotKindUseCase.class)
    void hackedItIsStrongerAndKeepsItsModel(RobotKindUseCase kind) {
        RobotUseCase robot = kind.build(game);
        int before = robot.life().max();

        robot.takeOver();

        assertEquals(kind, robot.kind());
        assertTrue(robot.isOnPlayersSide());
        assertTrue(robot.life().max() > before);
        assertEquals(kind, RobotKindUseCase.named(kind.name()));
        assertEquals(RobotKindUseCase.GUARD, RobotKindUseCase.named(""), "older saves do not say it");
    }

    @Test
    void theWarRobotWarnsStandsStillAndThenFiresAVolley() {
        WarRobotUseCase robot = put(0, new WarRobotUseCase(game), 5);

        assertTrue(robot.shoot());
        for (int frame = 1; frame < WarRobotUseCase.WARNING_FRAMES; frame++) {
            robot.setAction();
            assertEquals(0, shots(), "not yet: there is time to step aside");
        }
        for (int frame = 0; frame < WarRobotUseCase.VOLLEY * WarRobotUseCase.SHOT_FRAMES; frame++) {
            robot.setAction();
        }

        assertEquals(WarRobotUseCase.VOLLEY, shots());
        assertFalse(robot.shoot(), "the cannons have to cool down");
    }

    @Test
    void knockedOutTheWarRobotDoesNotFire() {
        WarRobotUseCase robot = put(0, new WarRobotUseCase(game), 5);
        robot.shoot();

        robot.stun(60);

        assertFalse(robot.isFiring());
    }

    @Test
    void theDroneCallsTheRobotsAround() {
        DroneRobotUseCase drone = put(0, new DroneRobotUseCase(game), 4);
        RobotUseCase near = put(1, new RobotUseCase(game), 7);
        near.face(Direction.RIGHT);
        RobotUseCase far = put(2, new RobotUseCase(game), 30);

        drone.setAction();

        assertTrue(((HunterBrainUseCase) near.brain()).isChasing());
        assertFalse(((HunterBrainUseCase) far.brain()).isChasing());
    }

    @Test
    void theMedicMendsItsSideAndHurtsNobody() {
        MedicRobotUseCase medic = put(0, new MedicRobotUseCase(game), 12);
        RobotUseCase damaged = put(1, new RobotUseCase(game), 13);
        damaged.life().drain(4);
        int life = damaged.life().current();

        for (int frame = 0; frame <= MedicRobotUseCase.MEND_EVERY; frame++) {
            medic.setAction();
        }

        assertTrue(damaged.life().current() > life);
        assertFalse(medic.isArmed());
        int before = playerUseCase.life().current();
        playerUseCase.combat().takeHit(medic);
        assertEquals(before, playerUseCase.life().current());
    }

    @Test
    void onThePlayersSideTheMedicHealsThem() {
        MedicRobotUseCase medic = put(0, new MedicRobotUseCase(game), 1);
        medic.takeOver();
        playerUseCase.life().drain(3);
        int before = playerUseCase.life().current();

        for (int frame = 0; frame <= MedicRobotUseCase.HEAL_EVERY; frame++) {
            medic.setAction();
        }

        assertTrue(playerUseCase.life().current() > before);
    }

    @Test
    void theSapperReachesOnlyWhoIsCloseAndWorksFaster() {
        SapperRobotUseCase robot = put(0, new SapperRobotUseCase(game), 1);

        assertTrue(robot.isArmed());
        assertTrue(robot.reachTiles() < 2);
        assertTrue(robot.workPower() > new RobotUseCase(game).workPower());
        assertTrue(new FactoryRobotUseCase(game).workPower() > robot.workPower());
    }

    @Test
    void theForkliftWarnsAndThenChargesInAStraightLine() {
        FactoryRobotUseCase robot = put(0, new FactoryRobotUseCase(game), 5);
        int start = robot.worldX();

        assertTrue(robot.shoot());
        for (int frame = 1; frame < FactoryRobotUseCase.WARNING_FRAMES; frame++) {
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
        FactoryRobotUseCase robot = put(0, new FactoryRobotUseCase(game), 4);
        put(1, new RobotUseCase(game), 2);
        robot.shoot();

        for (int frame = 0; frame < FactoryRobotUseCase.WARNING_FRAMES + FactoryRobotUseCase.CHARGE_FRAMES
                && !robot.isDazed(); frame++) {
            robot.update();
        }

        assertTrue(robot.isDazed());
        assertFalse(robot.isFiring());
    }

    private MissileUseCase missileOf(MissileRobotUseCase robot) {
        robot.shoot();
        for (int frame = 0; frame < MissileRobotUseCase.WARNING_FRAMES; frame++) {
            assertEquals(0, shots(), "not yet");
            robot.setAction();
        }
        return (MissileUseCase) Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).findFirst()
                .orElseThrow();
    }

    private void fly(MissileUseCase missileUseCase) {
        for (int frame = 0; frame < 200 && missileUseCase.isAlive(); frame++) {
            missileUseCase.update();
        }
        assertFalse(missileUseCase.isAlive());
    }

    @Test
    void theMissileBlowsUpOnThePlayer() {
        MissileUseCase missileUseCase = missileOf(put(0, new MissileRobotUseCase(game, RobotKindUseCase.MISSILE), 4));
        int before = playerUseCase.life().current();

        fly(missileUseCase);

        assertTrue(playerUseCase.life().current() < before);
    }

    @Test
    void theMissileOfAnAllyHurtsNeitherThePlayerNorTheirRobots() {
        MissileRobotUseCase robot = put(0, new MissileRobotUseCase(game, RobotKindUseCase.MISSILE), 1);
        robot.takeOver();
        RobotUseCase friend = put(1, new RobotUseCase(game), -2);
        friend.takeOver();
        int life = playerUseCase.life().current();
        int friendLife = friend.life().current();

        fly(missileOf(robot));

        assertEquals(life, playerUseCase.life().current());
        assertEquals(friendLife, friend.life().current());
    }

    @Test
    void theDesignWithTheTubesOverItsHeadFiresTwoInARow() {
        MissileRobotUseCase robot = put(0, new MissileRobotUseCase(game, RobotKindUseCase.ROCKET), 6);
        missileOf(robot);

        for (int frame = 0; frame < MissileRobotUseCase.SECOND_FRAMES; frame++) {
            robot.setAction();
        }

        assertEquals(2, shots());
        assertFalse(robot.isFiring());
    }

    @Test
    void onlyWhileItIsRepairedItSaysHowMuchIsDone() {
        RobotUseCase robot = put(0, new RobotUseCase(game), 1);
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

    private GunUseCase gunOf(SoldierUseCase soldierUseCase) {
        put(0, soldierUseCase, 6);
        soldierUseCase.startDying();
        for (int frame = 0; frame < 40; frame++) {
            soldierUseCase.updateDying();
        }
        return (GunUseCase) Arrays.stream(game.world().objectsHere()).filter(GunUseCase.class::isInstance).findFirst()
                .orElseThrow();
    }

    @Test
    void theGunOfAFallenSoldierIsTaken() {
        GunUseCase gunUseCase = gunOf(new SoldierUseCase(game));

        assertEquals(ItemId.MACHINE_GUN, gunUseCase.id());
        assertTrue(gunUseCase.pickUp(playerUseCase));
        assertTrue(playerUseCase.inventory().items().contains(gunUseCase));
    }

    @Test
    void theRecruitCarriesAPistol() {
        assertEquals(ItemId.PISTOL, gunOf(new RecruitUseCase(game)).id());
    }

    @Test
    void whoeverHasOneTakesOnlyTheBullets() {
        MachineGunUseCase own = new MachineGunUseCase(game.events());
        playerUseCase.inventory().add(own);
        GunUseCase gunUseCase = gunOf(new SoldierUseCase(game));
        int things = playerUseCase.inventory().size();

        gunUseCase.pickUp(playerUseCase);

        assertEquals(things, playerUseCase.inventory().size());
        assertEquals(1, own.amount());
        assertEquals(GunUseCase.LEFT_IN_IT, playerUseCase.pouch().count(Ammo.BULLET));
    }
}
