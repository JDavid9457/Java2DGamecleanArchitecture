package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.animal.WolfUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.input.UiStateUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** A robot of the player fights soldiers, robots and zombies, never an animal; and nobody shoots at the air. */
class RobotsAndAnimalsTest {

    private static final int TILE = 48;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            FakePorts.ports(), new UiStateUseCase(), events);

    @BeforeEach
    void emptyWorld() {
        Arrays.fill(game.world().monstersHere(), null);
    }

    private <T extends EntityUseCase> T put(int slot, T who, int tilesRight) {
        who.moveTo(game.player().worldX() + tilesRight * TILE, game.player().worldY());
        game.world().monstersHere()[slot] = who;
        return who;
    }

    private RobotUseCase ally() {
        RobotUseCase robot = put(0, RobotKindUseCase.GUARD.build(game), 1);
        robot.takeOver();
        return robot;
    }

    @Test
    void itDoesNotSeeAWolfAsAnEnemy() {
        RobotUseCase robot = ally();
        put(1, new WolfUseCase(game), 3);

        assertTrue(robot.senses().nearestEnemyOfThePlayer(8).isEmpty());
    }

    @Test
    void itStillGoesForSoldiersZombiesAndRobots() {
        RobotUseCase robot = ally();
        for (EntityUseCase enemy : new EntityUseCase[] { new SoldierUseCase(game), new ZombieUseCase(game),
                RobotKindUseCase.WAR.build(game) }) {
            put(1, enemy, 3);
            assertEquals(enemy, robot.senses().nearestEnemyOfThePlayer(8).orElseThrow());
        }
    }

    @Test
    void itsShotFliesPastAWolf() {
        RobotUseCase robot = ally();
        WolfUseCase wolf = put(1, new WolfUseCase(game), 2);
        robot.face(Direction.RIGHT);
        robot.shoot();

        for (int i = 0; i < 60; i++) {
            Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).filter(EntityUseCase::isAlive)
                    .forEach(EntityUseCase::update);
        }

        assertEquals(wolf.life().max(), wolf.life().current());
    }

    @Test
    void itsBlastsSpareTheAnimals() {
        RobotUseCase robot = ally();
        WolfUseCase wolf = put(1, new WolfUseCase(game), 1);
        SoldierUseCase soldier = put(2, new SoldierUseCase(game), 2);

        ExplosionUseCase.sparingThePlayer(game, robot, 3);

        assertEquals(wolf.life().max(), wolf.life().current());
        assertTrue(soldier.life().current() < soldier.life().max());
    }

    @ParameterizedTest
    @EnumSource(RobotKindUseCase.class)
    void aRobotThatSeesNobodyNeverShoots(RobotKindUseCase kind) {
        RobotUseCase robot = put(0, kind.build(game), 40);

        for (int i = 0; i < 1200; i++) {
            robot.update();
        }

        assertFalse(Arrays.stream(game.world().projectilesHere()).anyMatch(Objects::nonNull));
    }

    @Test
    void whatHappensFarAwayIsNotHeard() {
        put(0, new SoldierUseCase(game), 40).emitSound(SoundId.GUNSHOT);
        assertFalse(events.sounds.contains(SoundId.GUNSHOT));

        put(0, new SoldierUseCase(game), 9).emitSound(SoundId.GUNSHOT);
        assertTrue(events.sounds.contains(SoundId.GUNSHOT));
    }
}
