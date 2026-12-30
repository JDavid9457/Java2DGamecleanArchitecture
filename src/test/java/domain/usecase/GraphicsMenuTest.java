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
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.input.GraphicsInputUseCase;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.OptionsInputUseCase;
import domain.usecase.input.TitleInputUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The options window and its Graphics page, used with the keys as a player would. */
class GraphicsMenuTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Display display = new FakePorts.Display();
    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final GameContextUseCase game = GameContextUseCase.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input, new SettingsPorts(saved, display,
            new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final InputDispatcherUseCase dispatcher = new InputDispatcherUseCase(game);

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
        assertEquals(TitleInputUseCase.OPTIONS, game.ui().selectedOption);
    }

    @Test
    void backInTheOptionsReturnsToTheTitle() {
        OptionsInputUseCase.open(game.ui(), GameState.TITLE);

        press(GameAction.UP, GameAction.CONFIRM);

        assertEquals(GameState.TITLE, game.ui().state());
    }

    @Test
    void onTheTitleTheCursorSkipsEndGameBothWays() {
        OptionsInputUseCase.open(game.ui(), GameState.TITLE);
        game.ui().selectedOption = OptionsInputUseCase.CONTROLS_ROW;

        press(GameAction.DOWN);
        assertEquals(OptionsInputUseCase.BACK_ROW, game.ui().selectedOption);

        press(GameAction.UP);
        assertEquals(OptionsInputUseCase.CONTROLS_ROW, game.ui().selectedOption);
    }

    @Test
    void duringTheGameEndGameCanBeChosen() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);
        game.ui().selectedOption = OptionsInputUseCase.CONTROLS_ROW;

        press(GameAction.DOWN);

        assertEquals(OptionsInputUseCase.END_GAME_ROW, game.ui().selectedOption);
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
        OptionsInputUseCase.open(game.ui(), GameState.TITLE);

        press(GameAction.CONFIRM);
        assertEquals(GameState.GRAPHICS, game.ui().state());
        assertFalse(game.ui().showsWorld());

        press(GameAction.MENU);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInputUseCase.GRAPHICS_ROW, game.ui().selectedOption);
    }

    @Test
    void optionsOpenOnlyFromTheTitleOrTheGame() {
        UiStateUseCase ui = game.ui();
        assertThrows(IllegalArgumentException.class, () -> OptionsInputUseCase.open(ui, GameState.TRADE));
        assertThrows(NullPointerException.class, () -> OptionsInputUseCase.open(null, GameState.PLAY));
    }

    @Test
    void theOptionsWindowOpensGraphicsAndBackReturnsToIt() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);

        press(GameAction.CONFIRM);
        assertEquals(GameState.GRAPHICS, game.ui().state());
        assertTrue(game.ui().showsWorld());

        press(GameAction.DOWN, GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInputUseCase.GRAPHICS_ROW, game.ui().selectedOption);
    }

    @Test
    void leftAndRightChangeTheWindowSizeRightAway() {
        GraphicsInputUseCase.open(game.ui());

        press(GameAction.DOWN, GameAction.LEFT, GameAction.LEFT);

        assertEquals(WindowSize.TINY, display.windowSize);
        assertEquals(WindowSize.TINY, saved.saved.windowSize());

        press(GameAction.RIGHT);
        assertEquals(WindowSize.SMALL, display.windowSize);
    }

    @Test
    void enterSwitchesFullScreenRightAway() {
        GraphicsInputUseCase.open(game.ui());

        press(GameAction.CONFIRM);

        assertTrue(display.fullScreen);
        assertTrue(saved.saved.fullScreen());
    }
}
