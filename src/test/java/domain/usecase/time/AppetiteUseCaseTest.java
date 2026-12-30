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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.FoodUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.save.PlayerSaveUseCase;

/** The day goes by, the player gets hungry, and eating takes it away. */
class AppetiteUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final AppetiteUseCase appetiteUseCase = new AppetiteUseCase(game, game.clock());

    @BeforeEach
    void atEight() {
        appetiteUseCase.update();
    }

    private void hours(int hours) {
        game.clock().advance(hours * 60);
        appetiteUseCase.update();
    }

    @Test
    void theyStartWithoutHungerAndGetHungryAtNoon() {
        hours(3);
        assertFalse(playerUseCase.isHungry());

        hours(1);
        assertTrue(playerUseCase.isHungry());
    }

    @Test
    void starvingTheyWalkSlowerAndWeakenButNeverDie() {
        playerUseCase.update();
        int speed = playerUseCase.speed();
        hours(4);
        hours(3);

        playerUseCase.update();
        assertEquals(speed - 1, playerUseCase.speed());
        int life = playerUseCase.life().current();
        hours(1);
        assertEquals(life - 1, playerUseCase.life().current());
        for (int i = 0; i < 40; i++) {
            hours(1);
        }
        assertEquals(1, playerUseCase.life().current());
    }

    @Test
    void eatingTakesItAwayAlsoWithFullLife() {
        hours(4);
        FoodUseCase arepa = new FoodUseCase(game.events(), Meal.AREPA);

        arepa.useFromInventory(playerUseCase);

        assertFalse(playerUseCase.isHungry());
    }

    @Test
    void aSavedGameKeepsTheHunger() {
        hours(4);
        PlayerSaveUseCase save = new PlayerSaveUseCase(game, new ItemCatalogUseCase(game.events()));
        SaveSection saved = new SaveSection();
        save.writeTo(saved);

        game.restart();
        assertFalse(playerUseCase.isHungry());
        save.readFrom(saved);

        assertTrue(playerUseCase.isHungry());
    }

    @Test
    void whenTheClockIsSetTheHoursInBetweenDoNotCount() {
        appetiteUseCase.reset();

        hours(9);

        assertFalse(playerUseCase.isHungry());
        assertEquals(Hunger.SATISFIED, playerUseCase.hunger().waited());
    }
}
