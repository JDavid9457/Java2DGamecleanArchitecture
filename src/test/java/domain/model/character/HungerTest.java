package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.time.MealTime;
import domain.model.time.TimeOfDay;

class HungerTest {

    private static final TimeOfDay BETWEEN_MEALS = TimeOfDay.of(9, 30);

    private final Hunger hunger = new Hunger();

    @ParameterizedTest
    @EnumSource(MealTime.class)
    void atTheHourOfEachMealTheyGetHungryUntilTheyEat(MealTime meal) {
        assertEquals(Hunger.Change.NONE, hunger.minute(BETWEEN_MEALS));
        assertFalse(hunger.isHungry());

        assertEquals(Hunger.Change.HUNGRY, hunger.minute(meal.start()));
        assertTrue(hunger.isHungry());

        hunger.eat();
        assertFalse(hunger.isHungry());
        assertEquals(0, hunger.level());
    }

    @Test
    void afterSomeHoursTheyStarveAndGrowWeakerEveryHour() {
        hunger.minute(MealTime.LUNCH.start());
        for (int minute = 1; minute < Hunger.STARVING_AFTER; minute++) {
            assertEquals(Hunger.Change.NONE, hunger.minute(BETWEEN_MEALS));
        }
        assertFalse(hunger.isStarving());

        assertEquals(Hunger.Change.STARVING, hunger.minute(BETWEEN_MEALS));
        assertTrue(hunger.isStarving());
        assertEquals(1, hunger.level());
        for (int minute = 1; minute < 60; minute++) {
            assertEquals(Hunger.Change.NONE, hunger.minute(BETWEEN_MEALS));
        }
        assertEquals(Hunger.Change.WEAKER, hunger.minute(BETWEEN_MEALS));
    }

    @Test
    void anotherMealTimeDoesNotStartItAgain() {
        hunger.minute(MealTime.LUNCH.start());
        hunger.minute(BETWEEN_MEALS);

        hunger.minute(MealTime.DINNER.start());

        assertEquals(2, hunger.waited());
    }

    @Test
    void aSavedGameKeepsIt() {
        hunger.restore(75);
        assertEquals(75, hunger.waited());

        hunger.restore(-20);
        assertEquals(Hunger.SATISFIED, hunger.waited());
    }
}
