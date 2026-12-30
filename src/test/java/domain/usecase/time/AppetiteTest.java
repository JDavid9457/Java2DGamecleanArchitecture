package domain.usecase.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.character.Hunger;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.Meal;
import domain.model.save.SaveSection;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Food;
import domain.usecase.item.ItemCatalog;
import domain.usecase.save.PlayerSave;

/** The day goes by, the player gets hungry, and eating takes it away. */
class AppetiteTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Appetite appetite = new Appetite(game, game.clock());

    @BeforeEach
    void atEight() {
        appetite.update();
    }


    private void hours(int hours) {
        game.clock().advance(hours * 60);
        appetite.update();
    }

    @Test
    void theyStartWithoutHungerAndGetHungryAtNoon() {
        hours(3);
        assertFalse(player.isHungry());

        hours(1);
        assertTrue(player.isHungry());
    }

    @Test
    void starvingTheyWalkSlowerAndWeakenButNeverDie() {
        player.update();
        int speed = player.speed();
        hours(4);
        hours(3);

        player.update();
        assertEquals(speed - 1, player.speed());
        int life = player.life().current();
        hours(1);
        assertEquals(life - 1, player.life().current());
        for (int i = 0; i < 40; i++) {
            hours(1);
        }
        assertEquals(1, player.life().current());
    }

    @Test
    void eatingTakesItAwayAlsoWithFullLife() {
        hours(4);
        Food arepa = new Food(game.events(), Meal.AREPA);

        arepa.useFromInventory(player);

        assertFalse(player.isHungry());
    }

    @Test
    void aSavedGameKeepsTheHunger() {
        hours(4);
        PlayerSave save = new PlayerSave(game, new ItemCatalog(game.events()));
        SaveSection saved = new SaveSection();
        save.writeTo(saved);

        game.restart();
        assertFalse(player.isHungry());
        save.readFrom(saved);

        assertTrue(player.isHungry());
    }

    @Test
    void whenTheClockIsSetTheHoursInBetweenDoNotCount() {
        appetite.reset();

        hours(9);

        assertFalse(player.isHungry());
        assertEquals(Hunger.SATISFIED, player.hunger().waited());
    }
}
