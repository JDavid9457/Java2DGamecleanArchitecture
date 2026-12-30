package domain.usecase.villager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.trade.TradeOption;
import domain.model.workshop.WorkshopRow;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.input.MenuDeskUseCase;
import domain.usecase.input.TradeInputUseCase;
import domain.usecase.input.WorkshopInputUseCase;
import domain.usecase.item.PistolUseCase;

/** Vera sells guns and bullets in her armory, and improves weapons for money. */
class GunsmithUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    @Test
    void talkingToHerOpensTheTrade() {
        GunsmithUseCase vera = new GunsmithUseCase(game);

        vera.speak();

        assertSame(vera, game.ui().merchant);
        assertTrue(vera.inventory().items().stream().anyMatch(item -> item.id() == ItemId.SHOTGUN));
        assertTrue(vera.inventory().items().stream().anyMatch(item -> item.id() == ItemId.WEAPON_KIT));
    }

    private void askHerToImprove() {
        new GunsmithUseCase(game).speak();
        game.ui().changeState(GameState.TRADE);
        game.ui().selectedOption = game.ui().merchant.options().indexOf(TradeOption.IMPROVE);
        press(GameAction.CONFIRM);
    }

    private void press(GameAction key) {
        MenuDeskUseCase desk = new MenuDeskUseCase(game.ui(), game.audio());
        if (game.ui().state() == GameState.TRADE) {
            new TradeInputUseCase(desk, game).handle(key);
        } else {
            new WorkshopInputUseCase(desk, game.workshop()).handle(key);
        }
    }

    @Test
    void sheImprovesAWeaponForMoneyAndNoKit() {
        PistolUseCase pistol = new PistolUseCase(game.events());
        game.player().inventory().clear();
        game.player().inventory().add(pistol);
        game.player().equip(pistol);
        game.player().setCoins(1000);
        askHerToImprove();
        assertEquals(GameState.WORKSHOP, game.ui().state());
        int price = game.workshop().price(WorkshopRow.DAMAGE).orElseThrow();

        press(GameAction.CONFIRM);

        assertEquals("+1", pistol.mark());
        assertEquals(1000 - price, game.player().wallet().coins());
        assertTrue(game.workshop().price(WorkshopRow.DAMAGE).orElseThrow() > price, "the next level costs more");
        game.player().setCoins(1);
        press(GameAction.CONFIRM);
        assertEquals("+1", pistol.mark());
        assertEquals(1, game.player().wallet().coins());

        press(GameAction.MENU);
        assertEquals(GameState.TRADE, game.ui().state());
    }

    @Test
    void thePortableKitAsksForNoMoney() {
        PistolUseCase pistol = new PistolUseCase(game.events());
        game.player().inventory().add(pistol);
        game.workshop().openAtTheShop(pistol);
        game.workshop().open(pistol);

        assertTrue(game.workshop().price(WorkshopRow.DAMAGE).isEmpty());
    }

    @Test
    void theOthersDoNotImproveWeapons() {
        assertFalse(new CookUseCase(game).options().contains(TradeOption.IMPROVE));
    }

    @Test
    void sheIsInTheArmory() {
        game.placeAllEntities();

        assertEquals(1, Arrays.stream(game.world().npcs[GameMap.ARMORY.ordinal()])
                .filter(GunsmithUseCase.class::isInstance).count());
    }
}
