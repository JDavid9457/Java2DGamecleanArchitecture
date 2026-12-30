package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** T while playing: the clock jumps an hour, to see the whole day without waiting. */
class DebugTimeKeyTest {

    @Test
    void theDebugKeyMovesTheClockOneHour() {
        FakePorts.Input input = new FakePorts.Input();
        GameContextUseCase game = GameContextUseCase.create(new GameDimensions(48, new GridSize(20, 12)),
                new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                        new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                        new ResourceTextRepository())),
                new UiStateUseCase(), new FakePorts.Events());
        game.ui().changeState(GameState.PLAY);

        input.pressed.add(GameAction.ADVANCE_TIME);
        new InputDispatcherUseCase(game).processPendingInput();

        assertEquals("09:00", game.clock().time().toString());
    }
}
