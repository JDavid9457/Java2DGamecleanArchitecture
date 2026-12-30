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

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Food;
import domain.usecase.monster.Monster;
import domain.usecase.monster.Robot;

/** Deer, hens and wolves: who runs, who hunts and what they leave. */
class AnimalTest {

    private static final int TILE = 48;
    private static final int COL = 50;
    private static final int ROW = 50;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    @BeforeEach
    void anEmptyMeadow() {
        Arrays.fill(game.world().objectsHere(), null);
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().npcsHere(), null);
        player.moveTo(COL * TILE, ROW * TILE);
    }

    private <T extends Monster> T put(Function<Surroundings, T> kind, int cols) {
        T animal = kind.apply(game);
        animal.moveTo((COL + cols) * TILE, ROW * TILE);
        Entity[] slots = game.world().monstersHere();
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
        Deer deer = put(Deer::new, 3);

        frames(90);

        assertTrue(deer.senses().tilesToPlayer() > 6, "it is " + deer.senses().tilesToPlayer() + " tiles away");
    }

    @Test
    void leftAloneItGrazesNearItsPlace() {
        Deer deer = put(Deer::new, 20);

        for (int i = 0; i < 6000; i++) {
            frames(1);
            assertTrue(Math.abs(deer.worldX() / TILE - COL - 20) <= ShyBrain.ROAM_TILES + 2);
        }
    }

    @Test
    void aShyAnimalHurtsNobodyAndRobotsLeaveItAlone() {
        put(Chicken::new, 1);
        Robot robot = put(Robot::new, 2);
        robot.takeOver();
        int life = player.life().current();

        frames(300);

        assertEquals(life, player.life().current());
        assertTrue(robot.senses().nearestEnemyOfThePlayer(20).isEmpty());
    }

    @Test
    void aHenLaysEggsButNotForEver() {
        put(Chicken::new, 20);

        frames(Chicken.LAY_EVERY + 1);
        assertTrue(lying(ItemId.EGG) >= 1);
        frames(Chicken.LAY_EVERY * 6);

        assertEquals(Chicken.MOST_EGGS, lying(ItemId.EGG));
    }

    @Test
    void aWolfThatFindsThePlayerCallsThePack() {
        Wolf first = put(Wolf::new, 5);
        Wolf far = put(Wolf::new, 13);
        Wolf tooFar = put(Wolf::new, 30);

        frames(1);

        assertTrue(first.isHunting());
        assertTrue(far.isHunting());
        assertFalse(tooFar.isHunting());
    }

    @Test
    void aWolfBites() {
        put(Wolf::new, 4);
        int life = player.life().current();

        frames(200);

        assertTrue(player.life().current() < life);
    }

    @Test
    void harmlessOrNotTheyCanBeShot() {
        Stream.of(new Deer(game), new Chicken(game), new Wolf(game)).forEach(animal -> assertTrue(animal.canBeShot()));
        Robot ally = new Robot(game);
        ally.takeOver();

        assertFalse(ally.canBeShot());
    }

    @Test
    void theyLeaveSomethingWhenTheyDie() {
        Deer deer = put(Deer::new, 3);

        deer.dropLoot();

        assertEquals(1, lying(ItemId.MEAT));
        assertEquals(2, Stream.of(game.world().objectsHere()).filter(Objects::nonNull).findFirst().orElseThrow().amount());
    }

    @ParameterizedTest
    @EnumSource(Meal.class)
    void foodGivesLifeBackAndIsNotWasted(Meal meal) {
        Food food = new Food(game.events(), meal);
        food.setAmount(2);
        player.inventory().add(food);

        food.useFromInventory(player);
        assertEquals(2, food.amount());
        player.life().drain(5);
        int life = player.life().current();
        food.useFromInventory(player);

        assertEquals(1, food.amount());
        assertEquals(Math.min(player.life().max(), life + meal.life()), player.life().current());
    }
}
