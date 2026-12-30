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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;

/** A hacked robot told to fight for the player: it shoots monsters, not them. */
class AllyRobotTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final RobotUseCase robotUseCase = new RobotUseCase(game);

    @BeforeEach
    void anAlly() {
        robotUseCase.moveTo(playerUseCase.worldX() + 2 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = robotUseCase;
        robotUseCase.connect();
        robotUseCase.takeOver();
    }

    private ZombieUseCase zombieTilesRight(int tiles) {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(playerUseCase.worldX() + tiles * TILE, playerUseCase.worldY());
        game.world().monstersHere()[1] = zombieUseCase;
        return zombieUseCase;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.world().update();
        }
    }

    @Test
    void itShootsTheMonstersWithoutHurtingItselfOrThePlayer() {
        ZombieUseCase zombieUseCase = zombieTilesRight(6);
        int life = playerUseCase.life().current();

        // The laser gets ready (30) and flies there
        frames(80);

        assertTrue(zombieUseCase.life().current() < zombieUseCase.life().max());
        assertEquals(robotUseCase.life().max(), robotUseCase.life().current());
        assertEquals(life, playerUseCase.life().current());
    }

    @Test
    void itCanDefeatAMonsterAndThePlayerGetsTheExperience() {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.moveTo(playerUseCase.worldX() + 5 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[1] = slime;
        int before = playerUseCase.growth().progress().experience().exp();

        for (int i = 0; i < 600 && slime.isAlive(); i++) {
            game.world().update();
        }

        assertFalse(slime.isAlive());
        assertEquals(before + slime.exp(), playerUseCase.growth().progress().experience().exp());
    }

    @Test
    void itDoesNotStandInThePlayersWay() {
        robotUseCase.stun(10_000);
        int start = playerUseCase.worldX();
        FakePorts.Input input = (FakePorts.Input) game.input();
        input.held.add(GameAction.RIGHT);

        for (int i = 0; i < 90; i++) {
            playerUseCase.update();
        }

        assertTrue(playerUseCase.worldX() > start + 4 * TILE, "walked " + (playerUseCase.worldX() - start));
        assertEquals(robotUseCase.life().max(), robotUseCase.life().current());
    }

    @Test
    void onTopOfThePlayerItCanWalkAway() {
        robotUseCase.moveTo(playerUseCase.worldX(), playerUseCase.worldY());

        robotUseCase.goTo(new GridPoint(playerUseCase.worldX() / TILE + 4, playerUseCase.worldY() / TILE));
        frames(200);

        assertTrue(robotUseCase.senses().tilesToPlayer() > 3, "at " + robotUseCase.senses().tilesToPlayer());
    }

    // Out of its sight if it only protects the player
    @Test
    void toldToAttackItGoesAfterAFarEnemy() {
        ZombieUseCase zombieUseCase = zombieTilesRight(14);
        zombieUseCase.stun(5000);
        frames(120);
        assertTrue(robotUseCase.senses().tilesToPlayer() < 3, "protecting, it stays");

        robotUseCase.obey(HackOrder.ATTACK);
        frames(300);

        assertTrue(zombieUseCase.life().current() < zombieUseCase.life().max());
    }

    @Test
    void guardingAPlaceItShootsButDoesNotLeave() {
        robotUseCase.goTo(new GridPoint(playerUseCase.worldX() / TILE + 3, playerUseCase.worldY() / TILE));
        frames(120);
        double post = robotUseCase.senses().tilesToPlayer();
        ZombieUseCase zombieUseCase = zombieTilesRight(8);
        zombieUseCase.stun(5000);

        frames(120);

        assertEquals(post, robotUseCase.senses().tilesToPlayer());
        assertTrue(zombieUseCase.life().current() < zombieUseCase.life().max());
    }

    @Test
    void toldToBlowUpItRunsAtTheNearestEnemy() {
        ZombieUseCase zombieUseCase = zombieTilesRight(8);
        zombieUseCase.stun(5000);

        int life = playerUseCase.life().current();
        robotUseCase.obey(HackOrder.BLOW_UP);
        frames(300);

        assertTrue(((FakePorts.Events) game.events()).sounds.contains(SoundId.EXPLOSION));
        assertTrue(zombieUseCase.life().current() <= zombieUseCase.life().max() / 2);
        assertEquals(life, playerUseCase.life().current());
    }

    @Test
    void anotherOrderStopsTheCountdown() {
        robotUseCase.obey(HackOrder.BLOW_UP);
        frames(60);

        robotUseCase.obey(HackOrder.PROTECT);
        frames(600);

        assertTrue(robotUseCase.isUnderControl());
        assertFalse(((FakePorts.Events) game.events()).sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void withNobodyToFightItComesToThePlayer() {
        robotUseCase.moveTo(playerUseCase.worldX() + 6 * TILE, playerUseCase.worldY());

        frames(120);

        assertTrue(robotUseCase.senses().tilesToPlayer() < 3, "at " + robotUseCase.senses().tilesToPlayer() + " tiles");
    }

    @Test
    void itHoldsOutFourTimesLongerThanAnEnemy() {
        assertEquals(4 * new RobotUseCase(game).life().max(), robotUseCase.life().current());
    }

    @Test
    void itDoesNotGoHomeAtNight() {
        assertTrue(robotUseCase.comesOutAtNight());
        assertFalse(new RobotUseCase(game).comesOutAtNight());
    }

    @Test
    void itStaysOnThePlayersSideForGood() {
        frames(5 * 60 * 60);

        assertTrue(robotUseCase.isUnderControl());
        assertFalse(robotUseCase.isHostile());
        assertFalse(robotUseCase.canBeHacked());
    }

    @Test
    void aZombieCannotHurtIt() {
        ZombieUseCase zombieUseCase = zombieTilesRight(3);
        zombieUseCase.stun(0);
        robotUseCase.stun(1000);

        frames(400);

        assertEquals(robotUseCase.life().max(), robotUseCase.life().current());
    }

    // Blocking each other in a diagonal, neither in its row nor in its column
    @Test
    void itAlsoShootsAnEnemyStuckToItDiagonally() {
        ZombieUseCase zombieUseCase = zombieTilesRight(2);
        zombieUseCase.moveTo(robotUseCase.worldX() + 27, robotUseCase.worldY() + 29);
        zombieUseCase.stun(1000);

        frames(60);

        assertTrue(zombieUseCase.life().current() < zombieUseCase.life().max());
    }

    @Test
    void itFinishesOffASoldierThatShootsAtThem() {
        SoldierUseCase soldierUseCase = new SoldierUseCase(game);
        soldierUseCase.moveTo(playerUseCase.worldX() + 6 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[1] = soldierUseCase;

        frames(300);

        assertTrue(soldierUseCase.isDying() || !soldierUseCase.isAlive());
        assertTrue(robotUseCase.isUnderControl());
    }
}
