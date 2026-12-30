package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.PointerEvent;
import domain.model.game.Volume;
import domain.model.game.WindowSize;
import domain.model.geometry.Box;
import domain.model.menu.MenuArea;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.input.GraphicsInputUseCase;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.OptionsInputUseCase;
import domain.usecase.input.SoundInputUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The options window and its Sound and Graphics pages used with the mouse, as a player would. */
class OptionsMouseTest {

    // Music bar: 100 px wide at x = 400, one part of 10 px per volume step
    private static final Box MUSIC_BAR = new Box(400, 200, 100, 24);
    private static final Box SE_BAR = new Box(400, 248, 100, 24);

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Display display = new FakePorts.Display();
    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final GameContextUseCase game = GameContextUseCase.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input, new SettingsPorts(saved, display,
            new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final InputDispatcherUseCase dispatcher = new InputDispatcherUseCase(game);

    private void openOptions() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);
        game.ui().addOptionArea(OptionsInputUseCase.GRAPHICS_ROW, new Box(250, 150, 100, 40));
        game.ui().addOptionArea(OptionsInputUseCase.SOUND_ROW, new Box(250, 200, 100, 40));
        game.ui().addOptionArea(OptionsInputUseCase.BACK_ROW, new Box(250, 450, 100, 40));
    }

    private void openSound() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);
        SoundInputUseCase.open(game.ui());
        game.ui().addOptionArea(SoundInputUseCase.MUSIC_ROW, new Box(250, 200, 100, 40));
        game.ui().addMenuArea(MenuArea.slider(SoundInputUseCase.MUSIC_ROW, MUSIC_BAR));
        game.ui().addMenuArea(MenuArea.slider(SoundInputUseCase.SOUND_EFFECT_ROW, SE_BAR));
        game.ui().addOptionArea(SoundInputUseCase.BACK_ROW, new Box(250, 450, 100, 40));
    }

    private void mouse(PointerEvent.Type type, int x, int y) {
        input.pointer.add(new PointerEvent(type, x, y));
        dispatcher.processPendingInput();
    }

    @Test
    void clickingTheMusicBarSetsTheVolumeThereAndSavesIt() {
        openSound();

        mouse(PointerEvent.Type.CLICK, 435, 210); // 4th part

        assertEquals(new Volume(4), game.settings().musicVolume());
        assertEquals(new Volume(4), saved.saved.volumes().music());
        assertEquals(SoundInputUseCase.MUSIC_ROW, game.ui().selectedOption);
    }

    @Test
    void draggingTheBarFollowsThePointerEvenOutsideIt() {
        openSound();

        mouse(PointerEvent.Type.CLICK, 455, 258);
        mouse(PointerEvent.Type.DRAG, 480, 300);
        assertEquals(new Volume(9), game.settings().soundEffectVolume());

        mouse(PointerEvent.Type.DRAG, 100, 300);
        assertTrue(game.settings().soundEffectVolume().isMuted());
    }

    @Test
    void afterLettingGoDraggingDoesNothing() {
        openSound();
        mouse(PointerEvent.Type.CLICK, 455, 210);
        mouse(PointerEvent.Type.RELEASE, 455, 210);

        mouse(PointerEvent.Type.DRAG, 100, 210);

        assertEquals(new Volume(6), game.settings().musicVolume());
    }

    @Test
    void clickingARowChoosesIt() {
        openOptions();

        mouse(PointerEvent.Type.CLICK, 260, 160);

        assertEquals(GameState.GRAPHICS, game.ui().state());
    }

    @Test
    void clickingSoundOpensItsPageAndBackReturnsToTheOptions() {
        openOptions();
        mouse(PointerEvent.Type.CLICK, 260, 210);
        assertEquals(GameState.SOUND, game.ui().state());

        game.ui().clearMenuAreas();
        game.ui().addOptionArea(SoundInputUseCase.BACK_ROW, new Box(250, 450, 100, 40));
        mouse(PointerEvent.Type.CLICK, 260, 460);

        assertEquals(GameState.OPTIONS, game.ui().state());
        assertEquals(OptionsInputUseCase.SOUND_ROW, game.ui().selectedOption);
    }

    @Test
    void clickingBackLeavesTheOptions() {
        openOptions();

        mouse(PointerEvent.Type.CLICK, 260, 460);

        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void theWindowSizeArrowsMakeItSmallerAndBigger() {
        GraphicsInputUseCase.open(game.ui());
        game.ui().addMenuArea(MenuArea.step(GraphicsInputUseCase.WINDOW_SIZE_ROW, new Box(300, 250, 20, 40), -1));
        game.ui().addMenuArea(MenuArea.step(GraphicsInputUseCase.WINDOW_SIZE_ROW, new Box(500, 250, 20, 40), 1));

        mouse(PointerEvent.Type.CLICK, 305, 260);
        assertEquals(WindowSize.SMALL, display.windowSize);
        assertEquals(GraphicsInputUseCase.WINDOW_SIZE_ROW, game.ui().selectedOption);

        mouse(PointerEvent.Type.CLICK, 505, 260);
        assertEquals(WindowSize.NORMAL, display.windowSize);
    }

    @Test
    void clickingFullScreenSwitchesIt() {
        GraphicsInputUseCase.open(game.ui());
        game.ui().addOptionArea(GraphicsInputUseCase.FULL_SCREEN_ROW, new Box(450, 150, 24, 24));

        mouse(PointerEvent.Type.CLICK, 460, 160);

        assertTrue(display.fullScreen);
    }
}
