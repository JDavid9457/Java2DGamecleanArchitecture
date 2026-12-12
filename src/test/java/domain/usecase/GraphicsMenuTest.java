package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.WindowSize;
import domain.usecase.input.GraphicsInput;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.OptionsInput;
import domain.usecase.input.TitleInput;
import domain.usecase.input.UiState;
import org.junit.jupiter.api.Test;

/** The Graphics page, used with the keys as a player would: from the title and from the options. */
class GraphicsMenuTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Display display = new FakePorts.Display();
    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final GameContext game = GameContext.create(
            new GameDimensions(48, new GridSize(20, 12), new GridSize(50, 50)),
            new GamePorts(new FakePorts.Audio(), new FakePorts.Maps(), input, new SettingsPorts(saved, display)),
            new UiState(), new FakePorts.Events());
    private final InputDispatcher dispatcher = new InputDispatcher(game);

    private void press(GameAction... actions) {
        for (GameAction action : actions) {
            input.pressed.add(action);
        }
        dispatcher.processPendingInput();
    }

    @Test
    void theTitleMenuOpensGraphicsAndBackReturnsToIt() {
        press(GameAction.DOWN, GameAction.DOWN, GameAction.CONFIRM);

        assertEquals(GameState.GRAPHICS, game.ui.gameState);
        assertFalse(game.ui.showsWorld());

        press(GameAction.MENU);

        assertEquals(GameState.TITLE, game.ui.gameState);
        assertEquals(TitleInput.GRAPHICS, game.ui.selectedOption);
    }

    @Test
    void theOptionsWindowOpensGraphicsAndBackReturnsToIt() {
        game.ui.gameState = GameState.OPTIONS;

        press(GameAction.CONFIRM);
        assertEquals(GameState.GRAPHICS, game.ui.gameState);
        assertTrue(game.ui.showsWorld());

        press(GameAction.DOWN, GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.OPTIONS, game.ui.gameState);
        assertEquals(OptionsInput.GRAPHICS_ROW, game.ui.selectedOption);
    }

    @Test
    void leftAndRightChangeTheWindowSizeRightAway() {
        GraphicsInput.open(game.ui, GameState.TITLE);

        press(GameAction.DOWN, GameAction.LEFT, GameAction.LEFT);

        assertEquals(WindowSize.TINY, display.windowSize);
        assertEquals(WindowSize.TINY, saved.saved.windowSize());

        press(GameAction.RIGHT);
        assertEquals(WindowSize.SMALL, display.windowSize);
    }

    @Test
    void enterSwitchesFullScreenRightAway() {
        GraphicsInput.open(game.ui, GameState.OPTIONS);

        press(GameAction.CONFIRM);

        assertTrue(display.fullScreen);
        assertTrue(saved.saved.fullScreen());
    }
}
