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
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.OptionsInput;
import domain.usecase.input.SoundInput;
import domain.usecase.input.UiState;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The Sound page used with the keys, as a player would. */
class SoundMenuTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final GameContext game = GameContext.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(saved, new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final InputDispatcher dispatcher = new InputDispatcher(game);

    private void press(GameAction... actions) {
        for (GameAction action : actions) {
            input.pressed.add(action);
        }
        dispatcher.processPendingInput();
    }

    @Test
    void theOptionsOpenTheSoundPageAndEscReturnsToTheSoundRow() {
        OptionsInput.open(game.ui(), GameState.PLAY);

        press(GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.SOUND, game.ui().state());
        assertEquals(SoundInput.MUSIC_ROW, game.ui().selectedOption);

        press(GameAction.MENU);
        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInput.SOUND_ROW, game.ui().selectedOption);
    }

    @Test
    void leftAndRightChangeTheVolumeOfTheRowAndSaveIt() {
        OptionsInput.open(game.ui(), GameState.PLAY);
        SoundInput.open(game.ui());

        press(GameAction.RIGHT);
        assertEquals(new Volume(7), saved.saved.volumes().music());

        press(GameAction.DOWN, GameAction.LEFT, GameAction.LEFT);
        assertEquals(new Volume(4), saved.saved.volumes().effects());
        assertEquals(new Volume(7), saved.saved.volumes().music());
    }

    @Test
    void leftAndRightOnBackDoNothing() {
        SoundInput.open(game.ui());

        press(GameAction.UP, GameAction.RIGHT);

        assertEquals(SoundInput.BACK_ROW, game.ui().selectedOption);
        assertEquals(Volume.DEFAULT, game.settings().musicVolume());
    }

    @Test
    void enterOnBackReturnsToTheOptions() {
        SoundInput.open(game.ui());

        press(GameAction.UP, GameAction.CONFIRM);

        assertEquals(GameState.OPTIONS, game.ui().state());
    }

    @Test
    void fromTheTitleTheWorldStaysHidden() {
        OptionsInput.open(game.ui(), GameState.TITLE);
        SoundInput.open(game.ui());

        assertTrue(game.ui().optionsOverTitle());
        assertFalse(game.ui().showsWorld());
    }
}
