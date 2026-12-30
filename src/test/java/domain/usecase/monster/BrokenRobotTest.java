package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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
import domain.usecase.entity.SeveredPart;
import domain.usecase.entity.Smoke;

/** A robot never loses parts: damaged it smokes, broken it collapses, and only energy or a blast makes it blow up. */
class BrokenRobotTest {

    private static final int TILE = 48;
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

    private void finishOff(Edge edge) {
        Impact impact = new Impact(Direction.RIGHT, robot.worldX() - TILE, robot.worldY(), edge);
        player.combat().damageMonster(0, new PlayerCombat.Hit(ENOUGH, 0, impact));
        for (int i = 0; i < 180; i++) {
            game.world().update();
        }
    }

    private void hitForHalfOfItsLife() {
        robot.life().drain(robot.life().max() / 2);
    }

    private long puffs() {
        return game.world().particles.stream().filter(Smoke.class::isInstance).count();
    }

    @ParameterizedTest
    @EnumSource(Edge.class)
    void noHitTearsAnythingOffIt(Edge edge) {
        robot.struck(new Impact(Direction.RIGHT, robot.worldX() - TILE, robot.worldY(), edge), ENOUGH);

        assertTrue(game.world().particles.stream().noneMatch(SeveredPart.class::isInstance));
        assertEquals("monster/robot_down_1", robot.walkFrame().name());
    }

    @Test
    void itSmokesOnlyWhenBadlyDamaged() {
        robot.update();
        assertEquals(0, puffs());

        hitForHalfOfItsLife();
        robot.update();
        robot.update();

        assertEquals(1, puffs());
    }

    @Test
    void theSmokeGoesUpUntilItIsGone() {
        Smoke smoke = new Smoke(game, robot);
        int y = smoke.worldY();
        while (smoke.isAlive()) {
            smoke.update();
            assertTrue(smoke.worldY() < y);
            y = smoke.worldY();
        }
    }

    @Test
    void shutDownItCollapses() {
        robot.startDying();
        robot.updateDying();

        assertEquals("monster/robot_fallen", robot.walkFrame().name());
        assertFalse(robot.isUnseen());
    }

    @Test
    void anAllyCollapsesInItsOwnColor() {
        robot.takeOver();
        robot.startDying();
        robot.updateDying();

        assertEquals("monster/robot_ally_fallen", robot.walkFrame().name());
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
        int exp = player.growth().progress().experience().exp();

        player.combat().damageMonster(0, new PlayerCombat.Hit(ENOUGH, 0, Impact.of(player, Edge.CUTTING)));

        assertEquals(exp, player.growth().progress().experience().exp());
    }
}
