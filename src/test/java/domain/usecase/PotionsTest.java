package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BluePotionUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.RedPotionUseCase;
import org.junit.jupiter.api.Test;

/** The red potion heals, the blue one is a speed tonic; both leave an empty bottle to throw. */
class PotionsTest {

    private static final int FIFTEEN_SECONDS = 15 * 60;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    private void drink(domain.usecase.item.ItemUseCase potion) {
        playerUseCase.inventory().add(potion);
        playerUseCase.belongings().selectItem(playerUseCase.inventory().items().indexOf(potion));
    }

    @Test
    void withFullLifeTheRedPotionIsKeptForLater() {
        RedPotionUseCase potion = new RedPotionUseCase(game.events());

        drink(potion);

        assertTrue(playerUseCase.inventory().items().contains(potion));
        assertEquals(0, playerUseCase.pouch().count(Ammo.BOTTLE));
        assertTrue(((FakePorts.Events) game.events()).dialogues.contains(GameText.LIFE_ALREADY_FULL.text()));
    }

    @Test
    void theRedPotionHealsAndLeavesABottle() {
        playerUseCase.life().drain(4);
        int life = playerUseCase.life().current();

        drink(new RedPotionUseCase(game.events()));

        assertTrue(playerUseCase.life().current() > life);
        assertEquals(1, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void theRedPotionFillsThreeHeartsSoTwoFillThemAll() {
        playerUseCase.life().resetTo(12);
        playerUseCase.life().drain(12);

        drink(new RedPotionUseCase(game.events()));
        assertEquals(6, playerUseCase.life().current());

        drink(new RedPotionUseCase(game.events()));
        assertEquals(12, playerUseCase.life().current());
    }

    @Test
    void theBluePotionDoublesTheSpeedForFifteenSeconds() {
        int normal = playerUseCase.speed();

        drink(new BluePotionUseCase(game.events()));
        assertEquals(2 * normal, playerUseCase.speed());
        assertEquals(1, playerUseCase.pouch().count(Ammo.BOTTLE));

        for (int frame = 0; frame < FIFTEEN_SECONDS; frame++) {
            playerUseCase.update();
        }
        assertFalse(playerUseCase.haste().isActive());
        assertEquals(normal, playerUseCase.speed());
    }

    @Test
    void aHeavyWeaponStillSlowsTheTonicDown() {
        int normal = playerUseCase.speed();
        playerUseCase.equip(new MachineGunUseCase(game.events()));

        drink(new BluePotionUseCase(game.events()));

        assertEquals(2 * normal - 1, playerUseCase.speed());
    }

    @Test
    void aNewGameHasNoTonicAtWork() {
        drink(new BluePotionUseCase(game.events()));

        game.restart();

        assertFalse(playerUseCase.haste().isActive());
    }
}
