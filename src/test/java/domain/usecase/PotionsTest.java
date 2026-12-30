package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.entity.Player;
import domain.usecase.item.BluePotion;
import domain.usecase.item.MachineGun;
import domain.usecase.item.RedPotion;
import domain.usecase.text.GameText;
import org.junit.jupiter.api.Test;

/** The red potion heals, the blue one is a speed tonic; both leave an empty bottle to throw. */
class PotionsTest {

    private static final int FIFTEEN_SECONDS = 15 * 60;

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();

    private void drink(domain.usecase.item.Item potion) {
        player.inventory().add(potion);
        player.belongings().selectItem(player.inventory().items().indexOf(potion));
    }

    @Test
    void withFullLifeTheRedPotionIsKeptForLater() {
        RedPotion potion = new RedPotion(game.events());

        drink(potion);

        assertTrue(player.inventory().items().contains(potion));
        assertEquals(0, player.pouch().count(Ammo.BOTTLE));
        assertTrue(((FakePorts.Events) game.events()).dialogues.contains(GameText.LIFE_ALREADY_FULL.text()));
    }

    @Test
    void theRedPotionHealsAndLeavesABottle() {
        player.life().drain(4);
        int life = player.life().current();

        drink(new RedPotion(game.events()));

        assertTrue(player.life().current() > life);
        assertEquals(1, player.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void theRedPotionFillsThreeHeartsSoTwoFillThemAll() {
        player.life().resetTo(12);
        player.life().drain(12);

        drink(new RedPotion(game.events()));
        assertEquals(6, player.life().current());

        drink(new RedPotion(game.events()));
        assertEquals(12, player.life().current());
    }

    @Test
    void theBluePotionDoublesTheSpeedForFifteenSeconds() {
        int normal = player.speed();

        drink(new BluePotion(game.events()));
        assertEquals(2 * normal, player.speed());
        assertEquals(1, player.pouch().count(Ammo.BOTTLE));

        for (int frame = 0; frame < FIFTEEN_SECONDS; frame++) {
            player.update();
        }
        assertFalse(player.haste().isActive());
        assertEquals(normal, player.speed());
    }

    @Test
    void aHeavyWeaponStillSlowsTheTonicDown() {
        int normal = player.speed();
        player.equip(new MachineGun(game.events()));

        drink(new BluePotion(game.events()));

        assertEquals(2 * normal - 1, player.speed());
    }

    @Test
    void aNewGameHasNoTonicAtWork() {
        drink(new BluePotion(game.events()));

        game.restart();

        assertFalse(player.haste().isActive());
    }
}
