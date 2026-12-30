package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.PlayerUseCase;

/** A broken robot beeps and blows up, and the blast hurts whoever is near: the player and other monsters. */
class ExplosionUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

    private <T extends MonsterUseCase> T put(int slot, T monster, int tilesRight) {
        monster.moveTo(playerUseCase.worldX() + tilesRight * TILE, playerUseCase.worldY());
        game.world().monstersHere()[slot] = monster;
        return monster;
    }

    // The laser gun has given it more than it can take
    private void overload(RobotUseCase robot) {
        robot.struck(ImpactUseCase.of(playerUseCase, Edge.ENERGY), 1);
        robot.startDying();
    }

    private void burnTheFuse(MonsterUseCase robot, int frames) {
        for (int i = 0; i < frames; i++) {
            robot.updateDying();
        }
    }

    @Test
    void itBeepsBeforeItBlowsUp() {
        RobotUseCase robot = put(0, new RobotUseCase(game), 5);
        overload(robot);

        burnTheFuse(robot, ExplodingDeathUseCase.FUSE_FRAMES - 1);

        assertTrue(robot.isAlive());
        assertEquals(7, sounds.stream().filter(SoundId.BEEP::equals).count());
        assertFalse(sounds.contains(SoundId.EXPLOSION));

        burnTheFuse(robot, 1);

        assertFalse(robot.isAlive());
        assertTrue(sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void itHurtsThePlayerNearIt() {
        RobotUseCase robot = put(0, new RobotUseCase(game), 1);
        int before = playerUseCase.life().current();

        ExplosionUseCase.at(game, robot);

        assertTrue(playerUseCase.life().current() < before);
        assertFalse(playerUseCase.life().isEmpty(), "one blast does not kill a healthy player");
    }

    @Test
    void aPlayerWhoRanAwayIsSafe() {
        RobotUseCase robot = put(0, new RobotUseCase(game), 3);
        int before = playerUseCase.life().current();

        ExplosionUseCase.at(game, robot);

        assertEquals(before, playerUseCase.life().current());
    }

    @Test
    void itHurtsTheMonstersNearItButNotTheFarOnes() {
        RobotUseCase robot = put(0, new RobotUseCase(game), 5);
        ZombieUseCase near = put(1, new ZombieUseCase(game), 6);
        ZombieUseCase far = put(2, new ZombieUseCase(game), 9);

        ExplosionUseCase.at(game, robot);

        assertTrue(near.life().current() < near.life().max());
        assertEquals(far.life().max(), far.life().current());
    }

    @Test
    void oneRobotCanSetOffAnother() {
        RobotUseCase first = put(0, new RobotUseCase(game), 5);
        RobotUseCase second = put(1, new RobotUseCase(game), 6);
        second.life().drain(second.life().max() - 1);
        overload(first);

        burnTheFuse(first, ExplodingDeathUseCase.FUSE_FRAMES);

        assertTrue(second.isDying());
        burnTheFuse(second, ExplodingDeathUseCase.FUSE_FRAMES);
        assertEquals(2, sounds.stream().filter(SoundId.EXPLOSION::equals).count());
    }

    @Test
    void theBlastIsSeenForAMomentOnly() {
        ExplosionUseCase.at(game, put(0, new RobotUseCase(game), 5));

        assertTrue(game.world().particles.stream().anyMatch(ExplosionUseCase.class::isInstance));
        for (int i = 0; i < 30; i++) {
            game.world().update();
        }

        assertFalse(game.world().particles.stream().anyMatch(ExplosionUseCase.class::isInstance));
    }
}
