package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;
import domain.model.save.SlotSummary;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.SlotsInputUseCase;
import domain.usecase.input.TitleInputUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** LOAD GAME on the title screen, used with the keys as a player would. */
class LoadGameTest {

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Saves saves = new FakePorts.Saves();
    private final GameContextUseCase game = GameContextUseCase.create(
            new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), new StoragePorts(new FakePorts.Maps(), saves, new FakePorts
            .Thumbnails()),
                    input, new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final InputDispatcherUseCase dispatcher = new InputDispatcherUseCase(game);

    @BeforeEach
    void startOnTheTitle() {
        game.placeAllEntities();
        game.ui().changeState(GameState.TITLE);
    }

    private void press(GameAction... actions) {
        for (GameAction action : actions) {
            input.pressed.add(action);
        }
        dispatcher.processPendingInput();
    }

    @Test
    void withoutSavedGamesTheCursorJumpsOverLoadGame() {
        press(GameAction.DOWN);

        assertEquals(TitleInputUseCase.OPTIONS, game.ui().selectedOption);
        assertFalse(game.saves().anySaved());
    }

    @Test
    void aSavedGameIsChosenInTheListAndLoaded() {
        game.player().setCoins(55);
        game.saves().save(2);
        game.restart();

        press(GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.SLOTS, game.ui().state());
        assertEquals(1, game.ui().selectedOption);
        assertEquals(SlotSummary.Status.SAVED, game.ui().slots.get(1).status());

        press(GameAction.CONFIRM);

        assertEquals(GameState.PLAY, game.ui().state());
        assertEquals(55, game.player().wallet().coins());
    }

    @Test
    void anEmptySlotCannotBeLoaded() {
        game.saves().save(2);

        press(GameAction.DOWN, GameAction.CONFIRM, GameAction.UP, GameAction.CONFIRM);

        assertEquals(GameState.SLOTS, game.ui().state());
        assertEquals(SlotSummary.Status.FREE, game.ui().slots.get(0).status());
    }

    // The checksum was fine but a value is impossible: the game starts clean and the slot is marked
    @Test
    void aGameThatFailsToLoadIsMarkedDamagedAndTheGameStartsClean() {
        saves.save(1, new SaveGame(1, Map.of("player", new SaveSection().putInt("maxLife", -5))));
        game.player().setCoins(3);

        press(GameAction.DOWN, GameAction.CONFIRM, GameAction.CONFIRM);

        assertEquals(GameState.SLOTS, game.ui().state());
        assertEquals(SlotSummary.Status.DAMAGED, game.ui().slots.get(0).status());
        assertTrue(game.player().wallet().coins() != 3);
    }

    @Test
    void backReturnsToTheTitleOnLoadGame() {
        game.saves().save(1);

        press(GameAction.DOWN, GameAction.CONFIRM, GameAction.MENU);

        assertEquals(GameState.TITLE, game.ui().state());
        assertEquals(TitleInputUseCase.LOAD_GAME, game.ui().selectedOption);
        assertFalse(game.ui().choosingSlotToSave);

        // Over the title the list has no world behind it
        SlotsInputUseCase.openToLoad(game.ui(), game.saves());
        assertTrue(game.ui().menuOverTitle());
        assertFalse(game.ui().showsWorld());
    }

    @Test
    void aNewGameStartsFromZeroEvenAfterPlaying() {
        game.player().setCoins(999);

        press(GameAction.CONFIRM);

        assertEquals(GameState.CUTSCENE, game.ui().state());
        assertTrue(game.player().wallet().coins() != 999);
    }
}
