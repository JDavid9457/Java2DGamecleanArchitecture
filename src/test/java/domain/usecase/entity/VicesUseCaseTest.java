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
import domain.usecase.GameContextUseCase;
import domain.usecase.item.CigaretteUseCase;
import domain.usecase.item.LiquorUseCase;
import domain.usecase.item.MushroomUseCase;

/** Drinking, smoking and mushrooms, as the player uses them from the inventory. */
class VicesUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void nobodyAround() {
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().npcsHere(), null);
    }

    private void drink(int bottles) {
        LiquorUseCase liquorUseCase = new LiquorUseCase(game.events());
        liquorUseCase.setAmount(bottles + 1);
        playerUseCase.inventory().add(liquorUseCase);
        IntStream.range(0, bottles).forEach(i -> liquorUseCase.useFromInventory(playerUseCase));
        playerUseCase.inventory().remove(liquorUseCase);
    }

    private void smoke() {
        CigaretteUseCase cigaretteUseCase = new CigaretteUseCase(game.events());
        cigaretteUseCase.setAmount(2);
        cigaretteUseCase.useFromInventory(playerUseCase);
    }

    @Test
    void theBottlesAreKept() {
        drink(2);

        assertEquals(2, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void aDrinkGivesAHeartBack() {
        playerUseCase.life().drain(4);
        int before = playerUseCase.life().current();

        drink(1);

        assertEquals(before + 2, playerUseCase.life().current());
    }

    @Test
    void drinkingTooMuchLeavesAPuddleAndNoTimeForAnythingElse() {
        drink(Intoxication.DRINKS_TO_VOMIT);

        assertTrue(game.world().particles.stream().anyMatch(PuddleUseCase.class::isInstance));
        int x = playerUseCase.worldX();
        playerUseCase.pressEnter();
        playerUseCase.update();
        assertFalse(playerUseCase.isAttacking());
        assertEquals(x, playerUseCase.worldX());
    }

    @Test
    void beingSickNeverKills() {
        playerUseCase.life().drain(playerUseCase.life().max() - 1);

        for (int i = 0; i < 3 * Intoxication.DRINKS_TO_VOMIT; i++) {
            drink(1);
            smoke();
        }

        assertTrue(playerUseCase.life().current() >= 1);
    }

    @Test
    void theDrunkStaggerAndTheSoberDoNot() {
        VicesUseCase vicesUseCase = new VicesUseCase(game, playerUseCase);
        assertTrue(IntStream.range(0, 300).allMatch(i -> {
            vicesUseCase.update();
            return vicesUseCase.stagger(Direction.RIGHT) == Direction.RIGHT;
        }));

        IntStream.range(0, 3).forEach(i -> vicesUseCase.drink());

        assertTrue(IntStream.range(0, 300).anyMatch(i -> {
            vicesUseCase.update();
            return vicesUseCase.stagger(Direction.RIGHT) != Direction.RIGHT;
        }));
    }

    @Test
    void aCigaretteGivesManaForHalfAHeartAndLetsSmokeOut() {
        playerUseCase.mana().drain(3);
        int mana = playerUseCase.mana().current();
        int life = playerUseCase.life().current();

        smoke();
        IntStream.range(0, 60).forEach(i -> playerUseCase.update());

        assertEquals(mana + 2, playerUseCase.mana().current());
        assertEquals(life - 1, playerUseCase.life().current());
        assertTrue(game.world().particles.stream().anyMatch(SmokeUseCase.class::isInstance));
    }

    @Test
    void withTheMushroomTheManaComesBackAlone() {
        playerUseCase.mana().drain(3);
        int mana = playerUseCase.mana().current();
        MushroomUseCase mushroomUseCase = new MushroomUseCase(game.events());
        playerUseCase.inventory().add(mushroomUseCase);

        mushroomUseCase.useFromInventory(playerUseCase);
        IntStream.range(0, 300).forEach(i -> playerUseCase.update());

        assertTrue(playerUseCase.mana().current() > mana);
        assertTrue(playerUseCase.intoxication().visions() > 0);
    }

    @Test
    void aNewGameStartsSober() {
        drink(2);

        playerUseCase.setDefaultValues();

        assertEquals(0, playerUseCase.intoxication().drunkenness());
    }
}
