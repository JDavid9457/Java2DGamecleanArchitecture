package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.hack.HackOrder;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** A hacked robot told to fight for the player: it shoots monsters, not them, until it starts again. */
class AllyRobotTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Robot robot = new Robot(game);

    @BeforeEach
    void anAlly() {
        robot.moveTo(player.worldX() + 2 * TILE, player.worldY());
        game.world().monstersHere()[0] = robot;
        robot.connect();
        robot.obey(HackOrder.ALLY);
    }

    private Zombie zombieTilesRight(int tiles) {
        Zombie zombie = new Zombie(game);
        zombie.moveTo(player.worldX() + tiles * TILE, player.worldY());
        game.world().monstersHere()[1] = zombie;
        return zombie;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.world().update();
        }
    }

    @Test
    void itShootsTheMonstersWithoutHurtingItselfOrThePlayer() {
        Zombie zombie = zombieTilesRight(6);
        int life = player.life().current();

        // The laser gets ready (30) and flies there
        frames(80);

        assertTrue(zombie.life().current() < zombie.life().max());
        assertEquals(robot.life().max(), robot.life().current());
        assertEquals(life, player.life().current());
    }

    @Test
    void itCanDefeatAMonsterAndThePlayerGetsTheExperience() {
        GreenSlime slime = new GreenSlime(game);
        slime.moveTo(player.worldX() + 5 * TILE, player.worldY());
        game.world().monstersHere()[1] = slime;
        int before = player.progress().experience().exp();

        for (int i = 0; i < 600 && slime.isAlive(); i++) {
            game.world().update();
        }

        assertFalse(slime.isAlive());
        assertEquals(before + slime.exp(), player.progress().experience().exp());
    }

    @Test
    void withNobodyToFightItComesToThePlayer() {
        robot.moveTo(player.worldX() + 6 * TILE, player.worldY());

        frames(120);

        assertTrue(robot.tilesToPlayer() < 3, "at " + robot.tilesToPlayer() + " tiles");
    }

    @Test
    void itDoesNotGoHomeAtNight() {
        assertTrue(robot.comesOutAtNight());
        assertFalse(new Robot(game).comesOutAtNight());
    }

    @Test
    void afterAWhileItIsAnEnemyAgain() {
        frames(Robot.ALLY_FRAMES - 1);
        assertTrue(robot.isOnPlayersSide());
        assertFalse(robot.canBeHacked());

        frames(1);

        assertFalse(robot.isOnPlayersSide());
        assertTrue(robot.isHostile());
        assertTrue(robot.canBeHacked());
    }
}
