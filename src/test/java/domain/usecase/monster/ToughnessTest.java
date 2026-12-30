package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.animal.DeerUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Enemies keep up with the level of the player, also those that were already there. */
class ToughnessTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));

    @BeforeEach
    void emptyWorld() {
        Arrays.fill(game.world().monstersHere(), null);
    }

    private void playerIsAtLevel(int level) {
        game.player().growth().setProgress(new CharacterProgress(new Experience(level, 0, 1000),
                new CoreStats(12, level, level)));
    }

    private <T extends MonsterUseCase> T far(T monster) {
        monster.moveTo(game.player().worldX() + 30 * TILE, game.player().worldY());
        game.world().monstersHere()[0] = monster;
        monster.update();
        return monster;
    }

    @Test
    void whenThePlayerLevelsUpAnEnemyHasMoreLifeAndIsAsHurtAsItWas() {
        ZombieUseCase zombie = far(new ZombieUseCase(game));
        int own = zombie.life().max();
        zombie.life().drain(own / 2);

        playerIsAtLevel(6);
        zombie.update();

        assertEquals(5 * own, zombie.life().max());
        assertEquals(5 * own / 2, zombie.life().current());
    }

    @Test
    void eachLevelStartsFromItsOwnLife() {
        ZombieUseCase zombie = far(new ZombieUseCase(game));
        int own = zombie.life().max();

        for (int level = 2; level <= 6; level++) {
            playerIsAtLevel(level);
            zombie.update();
        }

        assertEquals(5 * own, zombie.life().max());
    }

    @Test
    void aRobotOfThePlayerAndADeerStayAsTheyAre() {
        playerIsAtLevel(6);
        RobotUseCase robot = far(RobotKindUseCase.GUARD.build(game));
        robot.takeOver();
        int friend = robot.life().max();
        robot.update();
        DeerUseCase deer = far(new DeerUseCase(game));

        assertEquals(friend, robot.life().max());
        assertEquals(new DeerUseCase(game).life().max(), deer.life().max());
    }

    @Test
    void theyHitHarderToo() {
        int first = lifeLostTo(1);
        int later = lifeLostTo(9);

        assertTrue(later > first, first + " -> " + later);
    }

    private int lifeLostTo(int level) {
        playerIsAtLevel(level);
        game.player().endInvincibility();
        game.player().restoreLifeAndMana();
        int before = game.player().life().current();
        game.player().combat().takeHit(new ZombieUseCase(game));
        return before - game.player().life().current();
    }
}
