package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.PointerEvent;
import domain.model.geometry.Box;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.TitleInput;
import domain.usecase.input.UiState;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The title menu used with the mouse, as a player would. */
class TitleMouseTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContext game = GameContext.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final InputDispatcher dispatcher = new InputDispatcher(game);

    // The title screen draws its four options one below the other
    @BeforeEach
    void drawTheTitleMenu() {
        for (int option = TitleInput.NEW_GAME; option <= TitleInput.QUIT; option++) {
            game.ui().addOptionArea(option, new Box(400, 300 + option * 48, 160, 40));
        }
    }

    private void mouse(PointerEvent.Type type, int x, int y) {
        input.pointer.add(new PointerEvent(type, x, y));
        dispatcher.processPendingInput();
    }

    @Test
    void pointingAtAnOptionSelectsItWithoutChoosingIt() {
        mouse(PointerEvent.Type.MOVE, 450, 300 + TitleInput.OPTIONS * 48 + 10);

        assertEquals(TitleInput.OPTIONS, game.ui().selectedOption);
        assertEquals(GameState.TITLE, game.ui().state());
    }

    @Test
    void pointingAtNothingKeepsTheSelection() {
        game.ui().selectedOption = TitleInput.LOAD_GAME;

        mouse(PointerEvent.Type.MOVE, 10, 10);

        assertEquals(TitleInput.LOAD_GAME, game.ui().selectedOption);
    }

    @Test
    void clickingAnOptionChoosesIt() {
        mouse(PointerEvent.Type.CLICK, 450, 300 + TitleInput.OPTIONS * 48 + 10);

        assertEquals(GameState.OPTIONS, game.ui().state());
    }

    @Test
    void clickingNewGameStartsTheGame() {
        mouse(PointerEvent.Type.CLICK, 450, 310);

        assertEquals(GameState.CUTSCENE, game.ui().state());
    }

    @Test
    void clickingOutsideTheOptionsDoesNothing() {
        mouse(PointerEvent.Type.CLICK, 10, 10);

        assertEquals(GameState.TITLE, game.ui().state());
        assertEquals(TitleInput.NEW_GAME, game.ui().selectedOption);
    }

    @Test
    void otherScreensIgnoreTheMouseForNow() {
        game.ui().changeState(GameState.PLAY);

        mouse(PointerEvent.Type.CLICK, 450, 310);

        assertEquals(GameState.PLAY, game.ui().state());
    }
}
