package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.WindowSize;
import domain.usecase.input.GraphicsInput;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.OptionsInput;
import domain.usecase.input.TitleInput;
import domain.usecase.input.UiState;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The options window and its Graphics page, used with the keys as a player would. */
class GraphicsMenuTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Display display = new FakePorts.Display();
    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final GameContext game = GameContext.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input, new SettingsPorts(saved, display, new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final InputDispatcher dispatcher = new InputDispatcher(game);

    private void press(GameAction... actions) {
        for (GameAction action : actions) {
            input.pressed.add(action);
        }
        dispatcher.processPendingInput();
    }

    @Test
    void theTitleMenuOpensTheOptionsAndEscReturnsToIt() {
        // Without saved games the cursor jumps over LOAD GAME: one step down is OPTIONS
        press(GameAction.DOWN, GameAction.CONFIRM);

        assertEquals(GameState.OPTIONS, game.ui().state());
        assertFalse(game.ui().showsWorld());

        press(GameAction.MENU);

        assertEquals(GameState.TITLE, game.ui().state());
        assertEquals(TitleInput.OPTIONS, game.ui().selectedOption);
    }

    @Test
    void backInTheOptionsReturnsToTheTitle() {
        OptionsInput.open(game.ui(), GameState.TITLE);

        press(GameAction.UP, GameAction.CONFIRM);

        assertEquals(GameState.TITLE, game.ui().state());
    }

    @Test
    void onTheTitleTheCursorSkipsEndGameBothWays() {
        OptionsInput.open(game.ui(), GameState.TITLE);
        game.ui().selectedOption = OptionsInput.CONTROLS_ROW;

        press(GameAction.DOWN);
        assertEquals(OptionsInput.BACK_ROW, game.ui().selectedOption);

        press(GameAction.UP);
        assertEquals(OptionsInput.CONTROLS_ROW, game.ui().selectedOption);
    }

    @Test
    void duringTheGameEndGameCanBeChosen() {
        OptionsInput.open(game.ui(), GameState.PLAY);
        game.ui().selectedOption = OptionsInput.CONTROLS_ROW;

        press(GameAction.DOWN);

        assertEquals(OptionsInput.END_GAME_ROW, game.ui().selectedOption);
    }

    @Test
    void escDuringTheGameOpensTheOptionsAndReturnsToTheGame() {
        game.ui().changeState(GameState.PLAY);

        press(GameAction.MENU);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertTrue(game.ui().showsWorld());

        press(GameAction.MENU);
        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void graphicsOpenedFromTheTitleOptionsKeepsTheWorldHidden() {
        OptionsInput.open(game.ui(), GameState.TITLE);

        press(GameAction.CONFIRM);
        assertEquals(GameState.GRAPHICS, game.ui().state());
        assertFalse(game.ui().showsWorld());

        press(GameAction.MENU);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInput.GRAPHICS_ROW, game.ui().selectedOption);
    }

    @Test
    void optionsOpenOnlyFromTheTitleOrTheGame() {
        UiState ui = game.ui();
        assertThrows(IllegalArgumentException.class, () -> OptionsInput.open(ui, GameState.TRADE));
        assertThrows(NullPointerException.class, () -> OptionsInput.open(null, GameState.PLAY));
    }

    @Test
    void theOptionsWindowOpensGraphicsAndBackReturnsToIt() {
        OptionsInput.open(game.ui(), GameState.PLAY);

        press(GameAction.CONFIRM);
        assertEquals(GameState.GRAPHICS, game.ui().state());
        assertTrue(game.ui().showsWorld());

        press(GameAction.DOWN, GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInput.GRAPHICS_ROW, game.ui().selectedOption);
    }

    @Test
    void leftAndRightChangeTheWindowSizeRightAway() {
        GraphicsInput.open(game.ui());

        press(GameAction.DOWN, GameAction.LEFT, GameAction.LEFT);

        assertEquals(WindowSize.TINY, display.windowSize);
        assertEquals(WindowSize.TINY, saved.saved.windowSize());

        press(GameAction.RIGHT);
        assertEquals(WindowSize.SMALL, display.windowSize);
    }

    @Test
    void enterSwitchesFullScreenRightAway() {
        GraphicsInput.open(game.ui());

        press(GameAction.CONFIRM);

        assertTrue(display.fullScreen);
        assertTrue(saved.saved.fullScreen());
    }
}
