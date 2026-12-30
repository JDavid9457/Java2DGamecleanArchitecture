package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;

/** Opening and closing the explored map screen. */
class MapInputTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final MenuDesk desk = new MenuDesk(game.ui(), game.audio());
    private final PlayInput playInput = new PlayInput(desk, game);
    private final MapInput mapInput = new MapInput(desk);

    @Test
    void mOpensAndClosesTheExploredMap() {
        game.ui().changeState(GameState.PLAY);

        playInput.handle(GameAction.MAP);
        assertEquals(GameState.MAP, game.ui().state());
        assertFalse(game.ui().worldRuns());
        assertTrue(game.ui().showsWorld());

        mapInput.handle(GameAction.MAP);
        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void escClosesTheExploredMap() {
        game.ui().changeState(GameState.MAP);

        mapInput.handle(GameAction.MENU);

        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void unrelatedKeysKeepTheMapOpen() {
        game.ui().changeState(GameState.MAP);

        mapInput.handle(GameAction.UP);
        mapInput.handle(GameAction.CONFIRM);
        mapInput.handle(GameAction.PAUSE);

        assertEquals(GameState.MAP, game.ui().state());
    }
}
