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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.CashUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.projectile.LaserUseCase;
import domain.usecase.scene.EntityCatalogUseCase;
import org.junit.jupiter.api.Test;

/** The zombie gets up once, the robot shoots lasers and does not get dizzy, the bandit steals and runs. */
class NewEnemiesTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    private void killFully(MonsterUseCase monsterUseCase) {
        monsterUseCase.startDying();
        for (int i = 0; i < 1000 && monsterUseCase.isDying(); i++) {
            monsterUseCase.updateDying();
        }
    }

    private void standNextToPlayer(MonsterUseCase monsterUseCase, int tiles) {
        monsterUseCase.moveTo(playerUseCase.worldX() + tiles * TILE, playerUseCase.worldY());
    }

    private long dropped(ItemId id) {
        return Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull).map(ItemUseCase::id)
                .filter(id::equals).count();
    }

    private int droppedMoney() {
        return Arrays.stream(game.world().objectsHere()).filter(CashUseCase.class::isInstance)
                .map(CashUseCase.class::cast)
                .mapToInt(CashUseCase::value).sum();
    }

    private void clearTheFloor() {
        Arrays.fill(game.world().objectsHere(), null);
    }

    @Test
    void theZombieGetsUpOnceWithHalfItsLife() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.life().drain(zombieUseCase.life().max());

        killFully(zombieUseCase);

        assertTrue(zombieUseCase.isAlive());
        assertTrue(zombieUseCase.hasGotUp());
        assertEquals(zombieUseCase.life().max() / 2, zombieUseCase.life().current());
    }

    @Test
    void theSecondFallIsTheLast() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        killFully(zombieUseCase);
        zombieUseCase.life().drain(zombieUseCase.life().max());

        killFully(zombieUseCase);

        assertFalse(zombieUseCase.isAlive());
    }

    @Test
    void aZombieBiteMakesThePlayerBleed() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        standNextToPlayer(zombieUseCase, 1);
        int life = playerUseCase.life().current();

        playerUseCase.combat().takeHit(zombieUseCase);

        assertTrue(playerUseCase.life().current() < life);
        assertTrue(((FakePorts.Events) game.events()).sounds.contains(SoundId.BITE));
        assertEquals(8, game.world().particles.size(), "big and small drops of blood");
    }

    @Test
    void theRobotShootsLasersAndABottleDoesNotMakeItDizzy() {
        RobotUseCase robotUseCase = new RobotUseCase(game);

        robotUseCase.makeDizzy(240);

        assertInstanceOf(LaserUseCase.class, robotUseCase.projectile());
        assertFalse(robotUseCase.isDazed());
    }

    @Test
    void aStoneStillKnocksTheRobotOut() {
        RobotUseCase robotUseCase = new RobotUseCase(game);

        robotUseCase.stun(300);

        assertTrue(robotUseCase.isStunned());
    }

    @Test
    void theBanditStealsUpToFiftyDollarsOnce() {
        playerUseCase.setCoins(123);
        BanditUseCase banditUseCase = new BanditUseCase(game);
        standNextToPlayer(banditUseCase, 1);

        playerUseCase.combat().takeHit(banditUseCase);
        playerUseCase.endInvincibility();
        playerUseCase.combat().takeHit(banditUseCase);

        assertEquals(BanditUseCase.MOST_STOLEN, banditUseCase.stolen());
        assertEquals(123 - BanditUseCase.MOST_STOLEN, playerUseCase.wallet().coins());
        assertTrue(banditUseCase.carriesLoot());
    }

    @Test
    void aPoorPlayerLosesNothing() {
        playerUseCase.setCoins(4);
        BanditUseCase banditUseCase = new BanditUseCase(game);
        standNextToPlayer(banditUseCase, 1);

        playerUseCase.combat().takeHit(banditUseCase);

        assertEquals(4, playerUseCase.wallet().coins());
        assertFalse(banditUseCase.carriesLoot());
    }

    @Test
    void withTheMoneyTheBanditRunsAway() {
        playerUseCase.setCoins(100);
        BanditUseCase banditUseCase = new BanditUseCase(game);
        standNextToPlayer(banditUseCase, 1);
        playerUseCase.combat().takeHit(banditUseCase);
        standNextToPlayer(banditUseCase, 3);

        banditUseCase.setAction();

        assertEquals(Direction.RIGHT, banditUseCase.direction());
    }

    @Test
    void beatenItDropsWhatItStoleInBillsAndCoins() {
        playerUseCase.setCoins(45);
        BanditUseCase banditUseCase = new BanditUseCase(game);
        standNextToPlayer(banditUseCase, 1);
        playerUseCase.combat().takeHit(banditUseCase);
        clearTheFloor();

        banditUseCase.dropLoot();

        // Two $20 bills and a $5 coin for what it stole, then what it carried
        assertTrue(droppedMoney() >= 45, "dropped $" + droppedMoney());
        assertTrue(dropped(ItemId.BANKNOTE) >= 2);
        assertTrue(dropped(ItemId.BRONZE_COIN) >= 1);
    }

    // One or two things at random, and the jackpot now and then (the battery of a robot is always there)
    private java.util.Set<ItemId> lootOf(java.util.function.Supplier<MonsterUseCase> enemy,
            java.util.Set<Integer> money) {
        java.util.Set<ItemId> seen = java.util.EnumSet.noneOf(ItemId.class);
        for (int i = 0; i < 400; i++) {
            clearTheFloor();
            enemy.get().dropLoot();
            long things = Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull)
                    .count() - dropped(ItemId.BATTERY);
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
        playerUseCase.pouch().add(domain.model.game.Ammo.BULLET, 1);
        java.util.Set<ItemId> seen = lootOf(() -> new SoldierUseCase(game), money);

        assertTrue(seen.containsAll(java.util.Set.of(ItemId.AMMO_BOX, ItemId.MEDKIT, ItemId.RED_POTION,
                ItemId.BANKNOTE, ItemId.CASH_BUNDLE)), seen.toString());
        assertTrue(money.contains(0), "sometimes no money at all");
        assertTrue(money.stream().anyMatch(m -> m >= 200), "sometimes a big pay");
    }

    @Test
    void aRobotCarriesCardsAndPotions() {
        java.util.Set<Integer> money = new java.util.HashSet<>();

        java.util.Set<ItemId> seen = lootOf(() -> new RobotUseCase(game), money);

        assertTrue(seen.containsAll(java.util.Set.of(ItemId.MONEY_CARD, ItemId.RED_POTION, ItemId.BLUE_POTION)),
                seen.toString());
        assertTrue(money.contains(0), "sometimes no card at all");
        assertTrue(money.stream().anyMatch(m -> m >= 400), "sometimes a big card");
    }

    @Test
    void aZombieCarriesLessThanASoldier() {
        for (int i = 0; i < 50; i++) {
            clearTheFloor();
            new ZombieUseCase(game).dropLoot();

            assertTrue(droppedMoney() <= 60, "zombie with $" + droppedMoney());
        }
    }

    @Test
    void theMapsCanNameTheNewEnemies() {
        EntityCatalogUseCase catalog = new EntityCatalogUseCase(game);

        assertInstanceOf(ZombieUseCase.class, catalog.create(new Placement(Placement.Kind.MONSTER, "ZOMBIE", 5, 5)));
        assertInstanceOf(RobotUseCase.class, catalog.create(new Placement(Placement.Kind.MONSTER, "ROBOT", 5, 5)));
        assertInstanceOf(BanditUseCase.class, catalog.create(new Placement(Placement.Kind.MONSTER, "BANDIT", 5, 5)));
    }
}
