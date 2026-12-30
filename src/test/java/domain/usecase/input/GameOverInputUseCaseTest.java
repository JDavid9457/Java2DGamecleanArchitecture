package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.GameAction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import org.junit.jupiter.api.Test;

/** After dying, the options answer only once they are on screen. */
class GameOverInputUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final UiStateUseCase ui = game.ui();
    private final GameOverInputUseCase input = new GameOverInputUseCase(new MenuDeskUseCase(ui, game.audio()), game);

    private void die(int framesAgo) {
        ui.changeState(GameState.GAME_OVER);
        ui.selectedOption = GameOverInputUseCase.RETRY;
        for (int i = 0; i < framesAgo; i++) {
            ui.countFrame();
        }
    }

    @Test
    void theKeysOfTheFightDoNotSkipTheScene() {
        die(GameOverInputUseCase.OPTIONS_AFTER_FRAMES - 1);

        input.handle(GameAction.CONFIRM);

        assertEquals(GameState.GAME_OVER, ui.state());
    }

    @Test
    void thenThePlayerCanTryAgain() {
        die(GameOverInputUseCase.OPTIONS_AFTER_FRAMES);

        input.handle(GameAction.CONFIRM);

        assertEquals(GameState.PLAY, ui.state());
        assertEquals(0, ui.framesOnThisScreen());
    }
}
