package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Placement;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.projectile.Laser;
import domain.usecase.world.EntityCatalog;
import org.junit.jupiter.api.Test;

/** The zombie gets up once, the robot shoots lasers and does not get dizzy, the bandit steals and runs. */
class NewEnemiesTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    private void killFully(Monster monster) {
        monster.dying = true;
        for (int i = 0; i < 1000 && monster.dying; i++) {
            monster.updateDying();
        }
    }

    private void standNextToPlayer(Monster monster, int tiles) {
        monster.worldX = player.worldX + tiles * TILE;
        monster.worldY = player.worldY;
    }

    private long dropped(ItemId id) {
        return Arrays.stream(game.world.objectsHere()).filter(Objects::nonNull).map(Item::id).filter(id::equals).count();
    }

    @Test
    void theZombieGetsUpOnceWithHalfItsLife() {
        Zombie zombie = new Zombie(game);
        zombie.life().drain(zombie.life().max());

        killFully(zombie);

        assertTrue(zombie.alive);
        assertTrue(zombie.hasGotUp());
        assertEquals(zombie.life().max() / 2, zombie.life().current());
    }

    @Test
    void theSecondFallIsTheLast() {
        Zombie zombie = new Zombie(game);
        killFully(zombie);
        zombie.life().drain(zombie.life().max());

        killFully(zombie);

        assertFalse(zombie.alive);
    }

    @Test
    void aZombieBiteMakesThePlayerBleed() {
        Zombie zombie = new Zombie(game);
        standNextToPlayer(zombie, 1);
        int life = player.life().current();

        player.combat().takeHit(zombie);

        assertTrue(player.life().current() < life);
        assertTrue(((FakePorts.Events) game.events).sounds.contains(SoundId.BITE));
        assertEquals(8, game.world.particles.size(), "big and small drops of blood");
    }

    @Test
    void theRobotShootsLasersAndABottleDoesNotMakeItDizzy() {
        Robot robot = new Robot(game);

        robot.makeDizzy(240);

        assertInstanceOf(Laser.class, robot.projectile);
        assertFalse(robot.isDazed());
    }

    @Test
    void aStoneStillKnocksTheRobotOut() {
        Robot robot = new Robot(game);

        robot.stun(300);

        assertTrue(robot.isStunned());
    }

    @Test
    void theBanditStealsUpToFiftyDollarsOnce() {
        player.setCoins(123);
        Bandit bandit = new Bandit(game);
        standNextToPlayer(bandit, 1);

        player.combat().takeHit(bandit);
        player.invincible = false;
        player.combat().takeHit(bandit);

        assertEquals(Bandit.MOST_STOLEN, bandit.stolen());
        assertEquals(123 - Bandit.MOST_STOLEN, player.wallet().coins());
        assertTrue(bandit.carriesLoot());
    }

    @Test
    void aPoorPlayerLosesNothing() {
        player.setCoins(4);
        Bandit bandit = new Bandit(game);
        standNextToPlayer(bandit, 1);

        player.combat().takeHit(bandit);

        assertEquals(4, player.wallet().coins());
        assertFalse(bandit.carriesLoot());
    }

    @Test
    void withTheMoneyTheBanditRunsAway() {
        player.setCoins(100);
        Bandit bandit = new Bandit(game);
        standNextToPlayer(bandit, 1);
        player.combat().takeHit(bandit);
        standNextToPlayer(bandit, 3);

        bandit.setAction();

        assertEquals(Direction.RIGHT, bandit.direction);
    }

    @Test
    void beatenItDropsWhatItStoleInBillsAndCoins() {
        player.setCoins(45);
        Bandit bandit = new Bandit(game);
        standNextToPlayer(bandit, 1);
        player.combat().takeHit(bandit);

        bandit.dropLoot();

        assertEquals(2, dropped(ItemId.BANKNOTE));
        assertEquals(1, dropped(ItemId.BRONZE_COIN));
    }

    @Test
    void theMapsCanNameTheNewEnemies() {
        EntityCatalog catalog = new EntityCatalog(game);

        assertInstanceOf(Zombie.class, catalog.create(new Placement(Placement.Kind.MONSTER, "ZOMBIE", 5, 5)));
        assertInstanceOf(Robot.class, catalog.create(new Placement(Placement.Kind.MONSTER, "ROBOT", 5, 5)));
        assertInstanceOf(Bandit.class, catalog.create(new Placement(Placement.Kind.MONSTER, "BANDIT", 5, 5)));
    }
}
