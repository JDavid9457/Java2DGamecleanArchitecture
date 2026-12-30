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
import domain.usecase.scene.EntityCatalog;
import org.junit.jupiter.api.Test;

/** The zombie gets up once, the robot shoots lasers and does not get dizzy, the bandit steals and runs. */
class NewEnemiesTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    private void killFully(Monster monster) {
        monster.startDying();
        for (int i = 0; i < 1000 && monster.isDying(); i++) {
            monster.updateDying();
        }
    }

    private void standNextToPlayer(Monster monster, int tiles) {
        monster.moveTo(player.worldX() + tiles * TILE, player.worldY());
    }

    private long dropped(ItemId id) {
        return Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull).map(Item::id).filter(id::equals).count();
    }

    private int droppedMoney() {
        return Arrays.stream(game.world().objectsHere()).filter(Cash.class::isInstance).map(Cash.class::cast)
                .mapToInt(Cash::value).sum();
    }

    private void clearTheFloor() {
        Arrays.fill(game.world().objectsHere(), null);
    }

    @Test
    void theZombieGetsUpOnceWithHalfItsLife() {
        Zombie zombie = new Zombie(game);
        zombie.life().drain(zombie.life().max());

        killFully(zombie);

        assertTrue(zombie.isAlive());
        assertTrue(zombie.hasGotUp());
        assertEquals(zombie.life().max() / 2, zombie.life().current());
    }

    @Test
    void theSecondFallIsTheLast() {
        Zombie zombie = new Zombie(game);
        killFully(zombie);
        zombie.life().drain(zombie.life().max());

        killFully(zombie);

        assertFalse(zombie.isAlive());
    }

    @Test
    void aZombieBiteMakesThePlayerBleed() {
        Zombie zombie = new Zombie(game);
        standNextToPlayer(zombie, 1);
        int life = player.life().current();

        player.combat().takeHit(zombie);

        assertTrue(player.life().current() < life);
        assertTrue(((FakePorts.Events) game.events()).sounds.contains(SoundId.BITE));
        assertEquals(8, game.world().particles.size(), "big and small drops of blood");
    }

    @Test
    void theRobotShootsLasersAndABottleDoesNotMakeItDizzy() {
        Robot robot = new Robot(game);

        robot.makeDizzy(240);

        assertInstanceOf(Laser.class, robot.projectile());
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
        player.endInvincibility();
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

        assertEquals(Direction.RIGHT, bandit.direction());
    }

    @Test
    void beatenItDropsWhatItStoleInBillsAndCoins() {
        player.setCoins(45);
        Bandit bandit = new Bandit(game);
        standNextToPlayer(bandit, 1);
        player.combat().takeHit(bandit);
        clearTheFloor();

        bandit.dropLoot();

        // Two $20 bills and a $5 coin for what it stole, then what it carried
        assertTrue(droppedMoney() >= 45, "dropped $" + droppedMoney());
        assertTrue(dropped(ItemId.BANKNOTE) >= 2);
        assertTrue(dropped(ItemId.BRONZE_COIN) >= 1);
    }

    // One or two things at random, and the jackpot now and then (the battery of a robot is always there)
    private java.util.Set<ItemId> lootOf(java.util.function.Supplier<Monster> enemy, java.util.Set<Integer> money) {
        java.util.Set<ItemId> seen = java.util.EnumSet.noneOf(ItemId.class);
        for (int i = 0; i < 400; i++) {
            clearTheFloor();
            enemy.get().dropLoot();
            long things = Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull).count() - dropped(ItemId.BATTERY);
            assertTrue(things >= 1 && things <= 3, things + " things");
            Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull).forEach(item -> seen.add(item.id()));
            money.add(droppedMoney());
        }
        return seen;
    }

    @Test
    void aSoldierCarriesThingsAtRandomAndSometimesItsBigPay() {
        java.util.Set<Integer> money = new java.util.HashSet<>();

        // With no bullets at all it also leaves some for its gun
        player.pouch().add(domain.model.game.Ammo.BULLET, 1);
        java.util.Set<ItemId> seen = lootOf(() -> new Soldier(game), money);

        assertTrue(seen.containsAll(java.util.Set.of(ItemId.AMMO_BOX, ItemId.MEDKIT, ItemId.RED_POTION,
                ItemId.BANKNOTE, ItemId.CASH_BUNDLE)), seen.toString());
        assertTrue(money.contains(0), "sometimes no money at all");
        assertTrue(money.stream().anyMatch(m -> m >= 200), "sometimes a big pay");
    }

    @Test
    void aRobotCarriesCardsAndPotions() {
        java.util.Set<Integer> money = new java.util.HashSet<>();

        java.util.Set<ItemId> seen = lootOf(() -> new Robot(game), money);

        assertTrue(seen.containsAll(java.util.Set.of(ItemId.MONEY_CARD, ItemId.RED_POTION, ItemId.BLUE_POTION)),
                seen.toString());
        assertTrue(money.contains(0), "sometimes no card at all");
        assertTrue(money.stream().anyMatch(m -> m >= 400), "sometimes a big card");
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
