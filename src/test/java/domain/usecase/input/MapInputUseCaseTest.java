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
import domain.usecase.GameContextUseCase;

/** Opening and closing the explored map screen. */
class MapInputUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final MenuDeskUseCase desk = new MenuDeskUseCase(game.ui(), game.audio());
    private final PlayInputUseCase playInputUseCase = new PlayInputUseCase(desk, game);
    private final MapInputUseCase mapInputUseCase = new MapInputUseCase(desk);

    @Test
    void mOpensAndClosesTheExploredMap() {
        game.ui().changeState(GameState.PLAY);

        playInputUseCase.handle(GameAction.MAP);
        assertEquals(GameState.MAP, game.ui().state());
        assertFalse(game.ui().worldRuns());
        assertTrue(game.ui().showsWorld());

        mapInputUseCase.handle(GameAction.MAP);
        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void escClosesTheExploredMap() {
        game.ui().changeState(GameState.MAP);

        mapInputUseCase.handle(GameAction.MENU);

        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void unrelatedKeysKeepTheMapOpen() {
        game.ui().changeState(GameState.MAP);

        mapInputUseCase.handle(GameAction.UP);
        mapInputUseCase.handle(GameAction.CONFIRM);
        mapInputUseCase.handle(GameAction.PAUSE);

        assertEquals(GameState.MAP, game.ui().state());
    }
}
