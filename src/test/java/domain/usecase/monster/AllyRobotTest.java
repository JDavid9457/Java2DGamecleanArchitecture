package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.hack.HackOrder;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** A hacked robot told to fight for the player: it shoots monsters, not them. */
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
        int before = player.growth().progress().experience().exp();

        for (int i = 0; i < 600 && slime.isAlive(); i++) {
            game.world().update();
        }

        assertFalse(slime.isAlive());
        assertEquals(before + slime.exp(), player.growth().progress().experience().exp());
    }

    @Test
    void itDoesNotStandInThePlayersWay() {
        robot.stun(10_000);
        int start = player.worldX();
        FakePorts.Input input = (FakePorts.Input) game.input();
        input.held.add(GameAction.RIGHT);

        for (int i = 0; i < 90; i++) {
            player.update();
        }

        assertTrue(player.worldX() > start + 4 * TILE, "walked " + (player.worldX() - start));
        assertEquals(robot.life().max(), robot.life().current());
    }

    @Test
    void onTopOfThePlayerItCanWalkAway() {
        robot.moveTo(player.worldX(), player.worldY());

        robot.goTo(new GridPoint(player.worldX() / TILE + 4, player.worldY() / TILE));
        frames(200);

        assertTrue(robot.senses().tilesToPlayer() > 3, "at " + robot.senses().tilesToPlayer());
    }

    // Out of its sight if it only protects the player
    @Test
    void toldToAttackItGoesAfterAFarEnemy() {
        Zombie zombie = zombieTilesRight(14);
        zombie.stun(5000);
        frames(120);
        assertTrue(robot.senses().tilesToPlayer() < 3, "protecting, it stays");

        robot.obey(HackOrder.ATTACK);
        frames(300);

        assertTrue(zombie.life().current() < zombie.life().max());
    }

    @Test
    void guardingAPlaceItShootsButDoesNotLeave() {
        robot.goTo(new GridPoint(player.worldX() / TILE + 3, player.worldY() / TILE));
        frames(120);
        double post = robot.senses().tilesToPlayer();
        Zombie zombie = zombieTilesRight(8);
        zombie.stun(5000);

        frames(120);

        assertEquals(post, robot.senses().tilesToPlayer());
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

    @Test
    void withNobodyToFightItComesToThePlayer() {
        robot.moveTo(player.worldX() + 6 * TILE, player.worldY());

        frames(120);

        assertTrue(robot.senses().tilesToPlayer() < 3, "at " + robot.senses().tilesToPlayer() + " tiles");
    }

    @Test
    void itHoldsOutFourTimesLongerThanAnEnemy() {
        assertEquals(4 * new Robot(game).life().max(), robot.life().current());
    }

    @Test
    void itDoesNotGoHomeAtNight() {
        assertTrue(robot.comesOutAtNight());
        assertFalse(new Robot(game).comesOutAtNight());
    }

    @Test
    void itStaysOnThePlayersSideForGood() {
        frames(5 * 60 * 60);

        assertTrue(robot.isUnderControl());
        assertFalse(robot.isHostile());
        assertFalse(robot.canBeHacked());
    }

    @Test
    void aZombieCannotHurtIt() {
        Zombie zombie = zombieTilesRight(3);
        zombie.stun(0);
        robot.stun(1000);

        frames(400);

        assertEquals(robot.life().max(), robot.life().current());
    }

    // Blocking each other in a diagonal, neither in its row nor in its column
    @Test
    void itAlsoShootsAnEnemyStuckToItDiagonally() {
        Zombie zombie = zombieTilesRight(2);
        zombie.moveTo(robot.worldX() + 27, robot.worldY() + 29);
        zombie.stun(1000);

        frames(60);

        assertTrue(zombie.life().current() < zombie.life().max());
    }

    @Test
    void itFinishesOffASoldierThatShootsAtThem() {
        Soldier soldier = new Soldier(game);
        soldier.moveTo(player.worldX() + 6 * TILE, player.worldY());
        game.world().monstersHere()[1] = soldier;

        frames(300);

        assertTrue(soldier.isDying() || !soldier.isAlive());
        assertTrue(robot.isUnderControl());
    }
}
