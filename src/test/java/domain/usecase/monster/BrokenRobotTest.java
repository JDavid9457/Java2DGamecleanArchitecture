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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.PlayerCombatUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.SeveredPartUseCase;
import domain.usecase.entity.SmokeUseCase;

/** A robot never loses parts: damaged it smokes, broken it collapses, and only energy or a blast makes it blow up. */
class BrokenRobotTest {

    private static final int TILE = 48;
    private static final int ENOUGH = 100;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;
    private final RobotUseCase robotUseCase = new RobotUseCase(game);

    @BeforeEach
    void aRobotOnTheMap() {
        robotUseCase.moveTo(playerUseCase.worldX() + 4 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = robotUseCase;
    }

    private void finishOff(Edge edge) {
        ImpactUseCase impactUseCase = new ImpactUseCase(Direction.RIGHT, robotUseCase.worldX() - TILE, robotUseCase
                .worldY(), edge);
        playerUseCase.combat().damageMonster(0, new PlayerCombatUseCase.Hit(ENOUGH, 0, impactUseCase));
        for (int i = 0; i < 180; i++) {
            game.world().update();
        }
    }

    private void hitForHalfOfItsLife() {
        robotUseCase.life().drain(robotUseCase.life().max() / 2);
    }

    private long puffs() {
        return game.world().particles.stream().filter(SmokeUseCase.class::isInstance).count();
    }

    @ParameterizedTest
    @EnumSource(Edge.class)
    void noHitTearsAnythingOffIt(Edge edge) {
        robotUseCase.struck(new ImpactUseCase(Direction.RIGHT, robotUseCase.worldX() - TILE, robotUseCase.worldY(),
                edge), ENOUGH);

        assertTrue(game.world().particles.stream().noneMatch(SeveredPartUseCase.class::isInstance));
        assertEquals("monster/robot_down_1", robotUseCase.walkFrame().name());
    }

    @Test
    void itSmokesOnlyWhenBadlyDamaged() {
        robotUseCase.update();
        assertEquals(0, puffs());

        hitForHalfOfItsLife();
        robotUseCase.update();
        robotUseCase.update();

        assertEquals(1, puffs());
    }

    @Test
    void theSmokeGoesUpUntilItIsGone() {
        SmokeUseCase smokeUseCase = new SmokeUseCase(game, robotUseCase);
        int y = smokeUseCase.worldY();
        while (smokeUseCase.isAlive()) {
            smokeUseCase.update();
            assertTrue(smokeUseCase.worldY() < y);
            y = smokeUseCase.worldY();
        }
    }

    @Test
    void shutDownItCollapses() {
        robotUseCase.startDying();
        robotUseCase.updateDying();

        assertEquals("monster/robot_fallen", robotUseCase.walkFrame().name());
        assertFalse(robotUseCase.isUnseen());
    }

    @Test
    void anAllyCollapsesInItsOwnColor() {
        robotUseCase.takeOver();
        robotUseCase.startDying();
        robotUseCase.updateDying();

        assertEquals("monster/robot_ally_fallen", robotUseCase.walkFrame().name());
    }

    @ParameterizedTest
    @EnumSource(Edge.class)
    void onlyEnergyAndBlastsMakeItBlowUp(Edge edge) {
        finishOff(edge);

        assertFalse(robotUseCase.isAlive());
        assertEquals(edge == Edge.ENERGY || edge == Edge.BLAST, sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void aRobotThatIsShuttingDownCannotBeDefeatedAgain() {
        playerUseCase.combat().defeat(robotUseCase);
        int exp = playerUseCase.growth().progress().experience().exp();

        playerUseCase.combat().damageMonster(0, new PlayerCombatUseCase.Hit(ENOUGH, 0, ImpactUseCase.of(playerUseCase,
                Edge.CUTTING)));

        assertEquals(exp, playerUseCase.growth().progress().experience().exp());
    }
}
