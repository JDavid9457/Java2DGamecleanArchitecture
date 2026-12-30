package domain.usecase.animal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.FoodUseCase;
import domain.usecase.monster.MonsterUseCase;
import domain.usecase.monster.RobotUseCase;

/** Deer, hens and wolves: who runs, who hunts and what they leave. */
class AnimalUseCaseTest {

    private static final int TILE = 48;
    private static final int COL = 50;
    private static final int ROW = 50;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void anEmptyMeadow() {
        Arrays.fill(game.world().objectsHere(), null);
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().npcsHere(), null);
        playerUseCase.moveTo(COL * TILE, ROW * TILE);
    }

    private <T extends MonsterUseCase> T put(Function<Surroundings, T> kind, int cols) {
        T animal = kind.apply(game);
        animal.moveTo((COL + cols) * TILE, ROW * TILE);
        EntityUseCase[] slots = game.world().monstersHere();
        slots[Arrays.asList(slots).indexOf(null)] = animal;
        return animal;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.world().update();
        }
    }

    private long lying(ItemId id) {
        return Stream.of(game.world().objectsHere()).filter(Objects::nonNull).filter(item -> item.id() == id).count();
    }

    @Test
    void aDeerRunsFromWhoeverGetsClose() {
        DeerUseCase deerUseCase = put(DeerUseCase::new, 3);

        frames(90);

        assertTrue(deerUseCase.senses().tilesToPlayer() > 6, "it is " + deerUseCase.senses().tilesToPlayer()
                + " tiles away");
    }

    @Test
    void leftAloneItGrazesNearItsPlace() {
        DeerUseCase deerUseCase = put(DeerUseCase::new, 20);

        for (int i = 0; i < 6000; i++) {
            frames(1);
            assertTrue(Math.abs(deerUseCase.worldX() / TILE - COL - 20) <= ShyBrainUseCase.ROAM_TILES + 2);
        }
    }

    @Test
    void aShyAnimalHurtsNobodyAndRobotsLeaveItAlone() {
        put(ChickenUseCase::new, 1);
        RobotUseCase robotUseCase = put(RobotUseCase::new, 2);
        robotUseCase.takeOver();
        int life = playerUseCase.life().current();

        frames(300);

        assertEquals(life, playerUseCase.life().current());
        assertTrue(robotUseCase.senses().nearestEnemyOfThePlayer(20).isEmpty());
    }

    @Test
    void aHenLaysEggsButNotForEver() {
        put(ChickenUseCase::new, 20);

        frames(ChickenUseCase.LAY_EVERY + 1);
        assertTrue(lying(ItemId.EGG) >= 1);
        frames(ChickenUseCase.LAY_EVERY * 6);

        assertEquals(ChickenUseCase.MOST_EGGS, lying(ItemId.EGG));
    }

    @Test
    void aWolfThatFindsThePlayerCallsThePack() {
        WolfUseCase first = put(WolfUseCase::new, 5);
        WolfUseCase far = put(WolfUseCase::new, 13);
        WolfUseCase tooFar = put(WolfUseCase::new, 30);

        frames(1);

        assertTrue(first.isHunting());
        assertTrue(far.isHunting());
        assertFalse(tooFar.isHunting());
    }

    @Test
    void aWolfBites() {
        put(WolfUseCase::new, 4);
        int life = playerUseCase.life().current();

        frames(200);

        assertTrue(playerUseCase.life().current() < life);
    }

    @Test
    void harmlessOrNotTheyCanBeShot() {
        Stream.of(new DeerUseCase(game), new ChickenUseCase(game), new WolfUseCase(game)).forEach(animal
                -> assertTrue(animal.canBeShot()));
        RobotUseCase ally = new RobotUseCase(game);
        ally.takeOver();

        assertFalse(ally.canBeShot());
    }

    @Test
    void theyLeaveSomethingWhenTheyDie() {
        DeerUseCase deerUseCase = put(DeerUseCase::new, 3);

        deerUseCase.dropLoot();

        assertEquals(1, lying(ItemId.MEAT));
        assertEquals(2, Stream.of(game.world().objectsHere()).filter(Objects::nonNull).findFirst().orElseThrow()
                .amount());
    }

    @ParameterizedTest
    @EnumSource(Meal.class)
    void foodGivesLifeBackAndIsNotWasted(Meal meal) {
        FoodUseCase foodUseCase = new FoodUseCase(game.events(), meal);
        foodUseCase.setAmount(2);
        playerUseCase.inventory().add(foodUseCase);

        foodUseCase.useFromInventory(playerUseCase);
        assertEquals(2, foodUseCase.amount());
        playerUseCase.life().drain(5);
        int life = playerUseCase.life().current();
        foodUseCase.useFromInventory(playerUseCase);

        assertEquals(1, foodUseCase.amount());
        assertEquals(Math.min(playerUseCase.life().max(), life + meal.life()), playerUseCase.life().current());
    }
}
