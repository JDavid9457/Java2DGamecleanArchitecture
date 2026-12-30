package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.usecase.entity.MerchantUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.monster.StalkerBrainUseCase;
import domain.usecase.monster.ZombieUseCase;
import org.junit.jupiter.api.Test;

/** The flashlight lights itself at night outside; without it the zombies run at the player. */
class FlashlightUseCaseTest {

    private static final int NIGHT = 13 * 60; // from 8:00 to 21:00

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @Test
    void byDayItStaysOff() {
        playerUseCase.inventory().add(new FlashlightUseCase(game.events()));

        assertFalse(game.isFlashlightOn());
    }

    @Test
    void atNightOutsideItLightsItself() {
        playerUseCase.inventory().add(new FlashlightUseCase(game.events()));
        game.clock().advance(NIGHT);

        assertTrue(game.isFlashlightOn());
    }

    @Test
    void indoorsItIsNeverDark() {
        playerUseCase.inventory().add(new FlashlightUseCase(game.events()));
        game.clock().advance(NIGHT);
        game.world().goToMap(GameMap.values()[1].ordinal());

        assertFalse(game.isDarkHere());
        assertFalse(game.isFlashlightOn());
    }

    @Test
    void inTheDarkWithoutALightZombiesRunAsFastAsThePlayer() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        game.clock().advance(NIGHT);

        zombieUseCase.setAction();

        assertTrue(zombieUseCase.huntsInTheDark());
        assertEquals(playerUseCase.speed(), zombieUseCase.speed());
    }

    @Test
    void withTheFlashlightZombiesStalkTheLightSlowly() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        playerUseCase.inventory().add(new FlashlightUseCase(game.events()));
        game.clock().advance(NIGHT);

        zombieUseCase.setAction();

        assertFalse(zombieUseCase.huntsInTheDark());
        assertTrue(zombieUseCase.stalksTheLight());
        assertInstanceOf(StalkerBrainUseCase.class, zombieUseCase.brain());
        assertEquals(2, zombieUseCase.speed());
    }

    @Test
    void atNightZombiesBiteHarderAndTakeHitsBetter() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.setAction();
        int dayAttack = zombieUseCase.attack();
        int dayDefense = zombieUseCase.defense();

        game.clock().advance(NIGHT);
        zombieUseCase.setAction();

        assertTrue(zombieUseCase.attack() > dayAttack);
        assertTrue(zombieUseCase.defense() > dayDefense);
    }

    @Test
    void theMerchantSellsFlashlights() {
        MerchantUseCase merchantUseCase = new MerchantUseCase(game);

        assertTrue(merchantUseCase.inventory().items().stream().anyMatch(FlashlightUseCase.class::isInstance));
    }
}
