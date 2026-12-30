package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.Volume;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.OptionsInputUseCase;
import domain.usecase.input.SoundInputUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The Sound page used with the keys, as a player would. */
class SoundMenuTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final GameContextUseCase game = GameContextUseCase.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(saved, new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final InputDispatcherUseCase dispatcher = new InputDispatcherUseCase(game);

    private void press(GameAction... actions) {
        for (GameAction action : actions) {
            input.pressed.add(action);
        }
        dispatcher.processPendingInput();
    }

    @Test
    void theOptionsOpenTheSoundPageAndEscReturnsToTheSoundRow() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);

        press(GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.SOUND, game.ui().state());
        assertEquals(SoundInputUseCase.MUSIC_ROW, game.ui().selectedOption);

        press(GameAction.MENU);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInputUseCase.SOUND_ROW, game.ui().selectedOption);
    }

    @Test
    void leftAndRightChangeTheVolumeOfTheRowAndSaveIt() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);
        SoundInputUseCase.open(game.ui());

        press(GameAction.RIGHT);
        assertEquals(new Volume(7), saved.saved.volumes().music());

        press(GameAction.DOWN, GameAction.LEFT, GameAction.LEFT);
        assertEquals(new Volume(4), saved.saved.volumes().effects());
        assertEquals(new Volume(7), saved.saved.volumes().music());
    }

    @Test
    void leftAndRightOnBackDoNothing() {
        SoundInputUseCase.open(game.ui());

        press(GameAction.UP, GameAction.RIGHT);

        assertEquals(SoundInputUseCase.BACK_ROW, game.ui().selectedOption);
        assertEquals(Volume.DEFAULT, game.settings().musicVolume());
    }

    @Test
    void enterOnBackReturnsToTheOptions() {
        SoundInputUseCase.open(game.ui());

        press(GameAction.UP, GameAction.CONFIRM);

        assertEquals(GameState.OPTIONS, game.ui().state());
    }

    @Test
    void fromTheTitleTheWorldStaysHidden() {
        OptionsInputUseCase.open(game.ui(), GameState.TITLE);
        SoundInputUseCase.open(game.ui());

        assertTrue(game.ui().optionsOverTitle());
        assertFalse(game.ui().showsWorld());
    }
}
