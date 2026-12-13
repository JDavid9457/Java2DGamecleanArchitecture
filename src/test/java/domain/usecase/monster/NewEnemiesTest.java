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
import domain.usecase.item.Cash;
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

    private int droppedMoney() {
        return Arrays.stream(game.world.objectsHere()).filter(Cash.class::isInstance).map(Cash.class::cast)
                .mapToInt(Cash::value).sum();
    }

    private void clearTheFloor() {
        Arrays.fill(game.world.objectsHere(), null);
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

        clearTheFloor();
        bandit.dropLoot();

        // What it stole ($45) and its own one or two $20 bills
        int money = droppedMoney();
        assertTrue(money == 65 || money == 85, "dropped $" + money);
        assertEquals(1, dropped(ItemId.BRONZE_COIN));
    }

    @Test
    void everySoldierCarriesItsPayInHundreds() {
        java.util.Set<Integer> pays = new java.util.TreeSet<>();
        for (int i = 0; i < 200; i++) {
            clearTheFloor();
            new Soldier(game).dropLoot();
            pays.add(droppedMoney());
        }

        assertEquals(java.util.Set.of(200, 400, 600, 800, 1000), pays);
    }

    @Test
    void everyRobotCarriesAMoneyCard() {
        for (int i = 0; i < 50; i++) {
            clearTheFloor();
            new Robot(game).dropLoot();

            assertEquals(1, dropped(ItemId.MONEY_CARD));
            assertTrue(droppedMoney() >= 50 && droppedMoney() <= 200, "card of $" + droppedMoney());
        }
    }

    @Test
    void aZombieCarriesLessThanASoldier() {
        for (int i = 0; i < 50; i++) {
            clearTheFloor();
            new Zombie(game).dropLoot();

            assertTrue(droppedMoney() <= 60, "zombie with $" + droppedMoney());
        }
    }

    @Test
    void theMapsCanNameTheNewEnemies() {
        EntityCatalog catalog = new EntityCatalog(game);

        assertInstanceOf(Zombie.class, catalog.create(new Placement(Placement.Kind.MONSTER, "ZOMBIE", 5, 5)));
        assertInstanceOf(Robot.class, catalog.create(new Placement(Placement.Kind.MONSTER, "ROBOT", 5, 5)));
        assertInstanceOf(Bandit.class, catalog.create(new Placement(Placement.Kind.MONSTER, "BANDIT", 5, 5)));
    }
}
