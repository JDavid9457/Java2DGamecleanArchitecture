package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Merchant;

/** The trade always opens on its first page and option, whatever menu was used before. */
class TradeOpeningTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    @Test
    void itForgetsTheCursorOfTheLastMenu() {
        game.ui().selectedOption = 4;
        game.ui().subState = TradeInput.SELL;

        game.openTradeWith(new Merchant(game));

        assertEquals(TradeInput.BUY_OPTION, game.ui().selectedOption);
        assertEquals(TradeInput.SELECT, game.ui().subState);
    }
}
