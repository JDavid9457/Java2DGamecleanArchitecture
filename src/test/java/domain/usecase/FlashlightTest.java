package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.Player;
import domain.usecase.item.Flashlight;
import domain.usecase.monster.StalkerBrain;
import domain.usecase.monster.Zombie;
import org.junit.jupiter.api.Test;

/** The flashlight lights itself at night outside; without it the zombies run at the player. */
class FlashlightTest {

    private static final int NIGHT = 13 * 60; // from 8:00 to 21:00

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();

    @Test
    void byDayItStaysOff() {
        player.inventory().add(new Flashlight(game.events()));

        assertFalse(game.isFlashlightOn());
    }

    @Test
    void atNightOutsideItLightsItself() {
        player.inventory().add(new Flashlight(game.events()));
        game.clock().advance(NIGHT);

        assertTrue(game.isFlashlightOn());
    }

    @Test
    void indoorsItIsNeverDark() {
        player.inventory().add(new Flashlight(game.events()));
        game.clock().advance(NIGHT);
        game.world().goToMap(GameMap.values()[1].ordinal());

        assertFalse(game.isDarkHere());
        assertFalse(game.isFlashlightOn());
    }

    @Test
    void inTheDarkWithoutALightZombiesRunAsFastAsThePlayer() {
        Zombie zombie = new Zombie(game);
        game.clock().advance(NIGHT);

        zombie.setAction();

        assertTrue(zombie.huntsInTheDark());
        assertEquals(player.speed(), zombie.speed());
    }

    @Test
    void withTheFlashlightZombiesStalkTheLightSlowly() {
        Zombie zombie = new Zombie(game);
        player.inventory().add(new Flashlight(game.events()));
        game.clock().advance(NIGHT);

        zombie.setAction();

        assertFalse(zombie.huntsInTheDark());
        assertTrue(zombie.stalksTheLight());
        assertInstanceOf(StalkerBrain.class, zombie.brain());
        assertEquals(2, zombie.speed());
    }

    @Test
    void atNightZombiesBiteHarderAndTakeHitsBetter() {
        Zombie zombie = new Zombie(game);
        zombie.setAction();
        int dayAttack = zombie.attack();
        int dayDefense = zombie.defense();

        game.clock().advance(NIGHT);
        zombie.setAction();

        assertTrue(zombie.attack() > dayAttack);
        assertTrue(zombie.defense() > dayDefense);
    }

    @Test
    void theMerchantSellsFlashlights() {
        Merchant merchant = new Merchant(game);

        assertTrue(merchant.inventory().items().stream().anyMatch(Flashlight.class::isInstance));
    }
}
