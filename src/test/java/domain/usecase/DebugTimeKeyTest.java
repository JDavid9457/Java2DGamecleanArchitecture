package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.UiState;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** T while playing: the clock jumps an hour, to see the whole day without waiting. */
class DebugTimeKeyTest {

    @Test
    void theDebugKeyMovesTheClockOneHour() {
        FakePorts.Input input = new FakePorts.Input();
        GameContext game = GameContext.create(new GameDimensions(48, new GridSize(20, 12)),
                new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                        new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
                new UiState(), new FakePorts.Events());
        game.ui().changeState(GameState.PLAY);

        input.pressed.add(GameAction.ADVANCE_TIME);
        new InputDispatcher(game).processPendingInput();

        assertEquals("09:00", game.clock().time().toString());
    }
}
