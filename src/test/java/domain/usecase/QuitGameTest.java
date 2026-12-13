package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.TitleInput;
import domain.usecase.input.UiState;
import org.junit.jupiter.api.Test;

/** QUIT asks the window to close: the domain never ends the program itself. */
class QuitGameTest {

    @Test
    void quitOnTheTitleClosesTheWindow() {
        FakePorts.Input input = new FakePorts.Input();
        FakePorts.Display display = new FakePorts.Display();
        GameContext game = GameContext.create(new GameDimensions(48, new GridSize(20, 12), new GridSize(50, 50)),
                new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                        new SettingsPorts(new FakePorts.Settings(), display)),
                new UiState(), new FakePorts.Events());
        game.ui.selectedOption = TitleInput.QUIT;

        input.pressed.add(GameAction.CONFIRM);
        new InputDispatcher(game).processPendingInput();

        assertTrue(display.closed);
    }
}
