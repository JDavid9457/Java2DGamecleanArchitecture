package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Impact;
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
        robot.takeOver();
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

    // Out of its sight if it only protects the player
    @Test
    void toldToAttackItGoesAfterAFarEnemy() {
        Zombie zombie = zombieTilesRight(14);
        zombie.stun(5000);
        frames(120);
        assertTrue(robot.tilesToPlayer() < 3, "protecting, it stays");

        robot.obey(HackOrder.ATTACK);
        frames(300);

        assertTrue(zombie.life().current() < zombie.life().max());
    }

    @Test
    void guardingAPlaceItShootsButDoesNotLeave() {
        robot.goTo(new GridPoint(player.worldX() / TILE + 3, player.worldY() / TILE));
        frames(120);
        double post = robot.tilesToPlayer();
        Zombie zombie = zombieTilesRight(8);
        zombie.stun(5000);

        frames(120);

        assertEquals(post, robot.tilesToPlayer());
        assertTrue(zombie.life().current() < zombie.life().max());
    }

    @Test
    void toldToBlowUpItRunsAtTheNearestEnemy() {
        Zombie zombie = zombieTilesRight(8);
        zombie.stun(5000);

        int life = player.life().current();
        robot.obey(HackOrder.BLOW_UP);
        frames(300);

        assertTrue(((FakePorts.Events) game.events()).sounds.contains(SoundId.EXPLOSION));
        assertTrue(zombie.life().current() <= zombie.life().max() / 2);
        assertEquals(life, player.life().current());
    }

    @Test
    void anotherOrderStopsTheCountdown() {
        robot.obey(HackOrder.BLOW_UP);
        frames(60);

        robot.obey(HackOrder.PROTECT);
        frames(600);

        assertTrue(robot.isUnderControl());
        assertFalse(((FakePorts.Events) game.events()).sounds.contains(SoundId.EXPLOSION));
    }

    // Nothing to shoot with: it does not stand there aiming
    @Test
    void withoutArmsItJustFollowsThePlayer() {
        for (int i = 0; i < 2; i++) {
            robot.face(Direction.DOWN);
            robot.struck(new Impact(Direction.RIGHT, robot.worldX() - TILE, robot.worldY(), Edge.CUTTING), 100);
        }
        robot.moveTo(player.worldX() + 6 * TILE, player.worldY());
        zombieTilesRight(9).stun(5000);

        frames(150);

        assertTrue(robot.tilesToPlayer() < 3, "at " + robot.tilesToPlayer() + " tiles");
    }

    @Test
    void withNobodyToFightItComesToThePlayer() {
        robot.moveTo(player.worldX() + 6 * TILE, player.worldY());

        frames(120);

        assertTrue(robot.tilesToPlayer() < 3, "at " + robot.tilesToPlayer() + " tiles");
    }

    @Test
    void itHoldsOutLongerOnlyWhileItIsAnAlly() {
        int whole = new Robot(game).life().max();
        assertEquals(2 * whole, robot.life().current());
        robot.life().drain(robot.life().max() - 3);

        frames(Robot.CONTROL_FRAMES);

        assertEquals(whole, robot.life().max());
        assertEquals(3, robot.life().current());
    }

    @Test
    void itDoesNotGoHomeAtNight() {
        assertTrue(robot.comesOutAtNight());
        assertFalse(new Robot(game).comesOutAtNight());
    }

    @Test
    void afterAWhileItIsAnEnemyAgain() {
        frames(Robot.CONTROL_FRAMES - 1);
        assertTrue(robot.isOnPlayersSide());
        assertFalse(robot.canBeHacked());

        frames(1);

        assertFalse(robot.isOnPlayersSide());
        assertTrue(robot.isHostile());
        assertTrue(robot.canBeHacked());
    }
}
