package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.text.GameText;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.ChainsawUseCase;
import domain.usecase.item.OverheatUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The rain is heard outside, not indoors; it cools the chainsaw faster; L starts or stops it. */
class RainTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), events);

    private void play(int frames) {
        for (int i = 0; i < frames; i++) {
            game.updateWorld();
        }
    }

    @Test
    void outsideTheRainIsHeardAndAnnounced() {
        game.weather().startRain(600);

        play(2);

        assertTrue(game.isRainingHere());
        assertTrue(events.sounds.contains(SoundId.RAIN));
    }

    @Test
    void theEndOfTheShowerIsAnnounced() {
        game.weather().startRain(3);

        play(5);

        assertTrue(events.messages.contains(GameText.RAIN_STOPS.text()));
    }

    @Test
    void indoorsItDoesNotRain() {
        game.world().goToMap(GameMap.values()[1].ordinal());
        game.weather().startRain(600);

        play(2);

        assertFalse(game.isRainingHere());
        assertFalse(events.sounds.contains(SoundId.RAIN));
    }

    @Test
    void theRainCoolsAHotChainsawTwiceAsFast() {
        ChainsawUseCase saw = new ChainsawUseCase(game.events());
        game.player().equip(saw);
        OverheatUseCase heat = saw.overheat().orElseThrow();
        while (!heat.isHot()) {
            heat.treeCut();
        }
        game.weather().startRain(10_000);

        play(10);

        // The chainsaw cools in 300 frames; ten frames of rain count as twenty
        assertEquals(1 - 20.0 / 300, heat.heatLeft(), 1e-9);
    }

    @Test
    void theDebugKeyStartsAndStopsTheRain() {
        game.ui().changeState(GameState.PLAY);
        InputDispatcherUseCase dispatcher = new InputDispatcherUseCase(game);

        input.pressed.add(GameAction.TOGGLE_RAIN);
        dispatcher.processPendingInput();
        boolean started = game.weather().isRaining();
        input.pressed.add(GameAction.TOGGLE_RAIN);
        dispatcher.processPendingInput();

        assertTrue(started);
        assertFalse(game.weather().isRaining());
    }
}
