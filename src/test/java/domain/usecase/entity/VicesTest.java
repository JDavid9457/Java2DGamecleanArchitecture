package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.character.Intoxication;
import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.item.Cigarette;
import domain.usecase.item.Liquor;
import domain.usecase.item.Mushroom;

/** Drinking, smoking and mushrooms, as the player uses them from the inventory. */
class VicesTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();

    @BeforeEach
    void nobodyAround() {
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().npcsHere(), null);
    }

    private void drink(int bottles) {
        Liquor liquor = new Liquor(game.events());
        liquor.setAmount(bottles + 1);
        player.inventory().add(liquor);
        IntStream.range(0, bottles).forEach(i -> liquor.useFromInventory(player));
        player.inventory().remove(liquor);
    }

    private void smoke() {
        Cigarette cigarette = new Cigarette(game.events());
        cigarette.setAmount(2);
        cigarette.useFromInventory(player);
    }

    @Test
    void theBottlesAreKept() {
        drink(2);

        assertEquals(2, player.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void aDrinkGivesAHeartBack() {
        player.life().drain(4);
        int before = player.life().current();

        drink(1);

        assertEquals(before + 2, player.life().current());
    }

    @Test
    void drinkingTooMuchLeavesAPuddleAndNoTimeForAnythingElse() {
        drink(Intoxication.DRINKS_TO_VOMIT);

        assertTrue(game.world().particles.stream().anyMatch(Puddle.class::isInstance));
        int x = player.worldX();
        player.pressEnter();
        player.update();
        assertFalse(player.isAttacking());
        assertEquals(x, player.worldX());
    }

    @Test
    void beingSickNeverKills() {
        player.life().drain(player.life().max() - 1);

        for (int i = 0; i < 3 * Intoxication.DRINKS_TO_VOMIT; i++) {
            drink(1);
            smoke();
        }

        assertTrue(player.life().current() >= 1);
    }

    @Test
    void theDrunkStaggerAndTheSoberDoNot() {
        Vices vices = new Vices(game, player);
        assertTrue(IntStream.range(0, 300).allMatch(i -> {
            vices.update();
            return vices.stagger(Direction.RIGHT) == Direction.RIGHT;
        }));

        IntStream.range(0, 3).forEach(i -> vices.drink());

        assertTrue(IntStream.range(0, 300).anyMatch(i -> {
            vices.update();
            return vices.stagger(Direction.RIGHT) != Direction.RIGHT;
        }));
    }

    @Test
    void aCigaretteGivesManaForHalfAHeartAndLetsSmokeOut() {
        player.mana().drain(3);
        int mana = player.mana().current();
        int life = player.life().current();

        smoke();
        IntStream.range(0, 60).forEach(i -> player.update());

        assertEquals(mana + 2, player.mana().current());
        assertEquals(life - 1, player.life().current());
        assertTrue(game.world().particles.stream().anyMatch(Smoke.class::isInstance));
    }

    @Test
    void withTheMushroomTheManaComesBackAlone() {
        player.mana().drain(3);
        int mana = player.mana().current();
        Mushroom mushroom = new Mushroom(game.events());
        player.inventory().add(mushroom);

        mushroom.useFromInventory(player);
        IntStream.range(0, 300).forEach(i -> player.update());

        assertTrue(player.mana().current() > mana);
        assertTrue(player.intoxication().visions() > 0);
    }

    @Test
    void aNewGameStartsSober() {
        drink(2);

        player.setDefaultValues();

        assertEquals(0, player.intoxication().drunkenness());
    }
}
