package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.character.BodyPart;
import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Impact;
import domain.usecase.entity.Player;
import domain.usecase.entity.PlayerCombat;

/** Bullets and blades take a robot apart and it shuts down; only energy or a blast makes it blow up. */
class MaimedRobotTest {

    private static final int TILE = 48;
    private static final int HIGH = -20;
    private static final int LEVEL = 0;
    private static final int LOW = 20;
    private static final int ENOUGH = 100;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;
    private final Robot robot = new Robot(game);

    @BeforeEach
    void aRobotOnTheMap() {
        robot.moveTo(player.worldX() + 4 * TILE, player.worldY());
        game.world().monstersHere()[0] = robot;
    }

    private void tearOff(int lower) {
        robot.face(Direction.DOWN);
        robot.struck(new Impact(Direction.RIGHT, robot.worldX() - TILE, robot.worldY() + lower, Edge.CUTTING), ENOUGH);
    }

    // It fires, the shot lands, and it gets ready again while it is knocked out
    private boolean canShootAgainAfter(int frames) {
        wait(Robot.ONE_ARM_WAIT + 1);
        robot.shoot();
        robot.projectile().vanish();
        wait(frames);
        return robot.canShoot();
    }

    private void wait(int frames) {
        robot.stun(frames + 1);
        for (int i = 0; i < frames; i++) {
            robot.update();
        }
    }

    private void finishOff(Edge edge) {
        Impact impact = new Impact(Direction.RIGHT, robot.worldX() - TILE, robot.worldY(), edge);
        player.combat().damageMonster(0, new PlayerCombat.Hit(ENOUGH, 0, impact));
        for (int i = 0; i < 150; i++) {
            game.world().update();
        }
    }

    @Test
    void withOneArmItShootsSlower() {
        assertTrue(canShootAgainAfter(40));

        tearOff(LEVEL);

        assertFalse(canShootAgainAfter(40));
        assertTrue(canShootAgainAfter(Robot.ONE_ARM_WAIT));
    }

    @Test
    void withoutArmsItCannotShoot() {
        tearOff(LEVEL);
        tearOff(LEVEL);

        assertFalse(canShootAgainAfter(200));
    }

    @Test
    void withoutLegsItStaysWhereItIsButStillShoots() {
        tearOff(LOW);
        robot.face(Direction.LEFT); // It sees the player
        int x = robot.worldX();
        int y = robot.worldY();

        for (int i = 0; i < 200; i++) {
            robot.update();
        }

        assertEquals(x, robot.worldX());
        assertEquals(y, robot.worldY());
        assertSame(robot.projectile(), game.world().projectilesHere()[0]);
    }

    @Test
    void withoutItsHeadItStopsAtOnce() {
        tearOff(HIGH);

        assertFalse(robot.has(BodyPart.HEAD));
        assertTrue(robot.life().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Edge.class)
    void onlyEnergyAndBlastsMakeItBlowUp(Edge edge) {
        finishOff(edge);

        assertFalse(robot.isAlive());
        assertEquals(edge == Edge.ENERGY || edge == Edge.BLAST, sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void aRobotThatIsShuttingDownCannotBeDefeatedAgain() {
        player.combat().defeat(robot);
        int exp = player.progress().experience().exp();

        player.combat().damageMonster(0, new PlayerCombat.Hit(ENOUGH, 0, Impact.of(player, Edge.CUTTING)));

        assertEquals(exp, player.progress().experience().exp());
    }
}
