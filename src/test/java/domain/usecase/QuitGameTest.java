package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.TitleInputUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** QUIT asks the window to close: the domain never ends the program itself. */
class QuitGameTest {

    @Test
    void quitOnTheTitleClosesTheWindow() {
        FakePorts.Input input = new FakePorts.Input();
        FakePorts.Display display = new FakePorts.Display();
        GameContextUseCase game = GameContextUseCase.create(new GameDimensions(48, new GridSize(20, 12)),
                new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                        new SettingsPorts(new FakePorts.Settings(), display, new ResourceTextRepository())),
                new UiStateUseCase(), new FakePorts.Events());
        game.ui().selectedOption = TitleInputUseCase.QUIT;

        input.pressed.add(GameAction.CONFIRM);
        new InputDispatcherUseCase(game).processPendingInput();

        assertTrue(display.closed);
    }
}
