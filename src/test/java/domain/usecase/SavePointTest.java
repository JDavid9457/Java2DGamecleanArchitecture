package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.PointerEvent;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.SaveInput;
import domain.usecase.input.SlotsInput;
import domain.usecase.input.UiState;
import domain.usecase.item.Item;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.text.GameText;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The old computer on the map: facing it, Enter asks whether to save, and Yes saves. */
class SavePointTest {

    private static final int TILE = 48;
    private static final int STOPPED_BELOW = 32;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Saves saves = new FakePorts.Saves();
    private final FakePorts.Events events = new FakePorts.Events();
    private final FakePorts.Thumbnails thumbnails = new FakePorts.Thumbnails();
    private final GameContext game = GameContext.create(
            new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), new StoragePorts(new FakePorts.Maps(), saves, thumbnails), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), events);
    private final InputDispatcher dispatcher = new InputDispatcher(game);

    @BeforeEach
    void placeTheWorld() {
        game.placeAllEntities();
    }

    private void press(GameAction... actions) {
        for (GameAction action : actions) {
            input.pressed.add(action);
        }
        dispatcher.processPendingInput();
    }

    private Item savePoint() {
        for (Item item : game.world().objects[0]) {
            if (item != null && item.id() == ItemId.SAVE_POINT) {
                return item;
            }
        }
        throw new AssertionError("No save point on the world map");
    }

    // Opens the list from the computer, as a player would
    private void useTheComputer() {
        SlotsInput.openToSave(game.ui(), game.saves());
    }

    @Test
    void enterInFrontOfTheComputerOpensTheListInsteadOfSwinging() {
        Player player = game.player();
        Item computer = savePoint();
        player.moveTo(computer.worldX(), player.worldY());
        // Where the player stops when walking up to it: the feet (the solid area) touch its bottom
        player.moveTo(player.worldX(), computer.worldY() + STOPPED_BELOW);
        player.face(Direction.UP);
        player.pressEnter();

        player.update();

        assertEquals(GameState.SLOTS, game.ui().state());
        assertTrue(game.ui().choosingSlotToSave);
        assertEquals(SaveGameUseCase.SLOTS, game.ui().slots.size());
        assertFalse(player.isAttacking());
        assertEquals(computer.worldY() + STOPPED_BELOW, player.worldY());
    }

    @Test
    void theComputerIsSolidAndCannotBeTaken() {
        Item computer = savePoint();

        assertTrue(computer.isSolid());
        assertFalse(computer.pickUp(game.player()));
    }

    @Test
    void choosingAFreeSlotAsksToSaveThereWithYesSelected() {
        useTheComputer();

        press(GameAction.DOWN, GameAction.CONFIRM);

        assertEquals(GameState.SAVE, game.ui().state());
        assertEquals(2, game.ui().slotToSave);
        assertEquals(GameText.SAVE_QUESTION.formatted(2), game.ui().dialogue());
        assertEquals(SaveInput.YES, game.ui().selectedOption);
        assertFalse(saves.exists(2));
    }

    @Test
    void yesSavesThereTakesItsPictureAndShowsTheNotice() {
        useTheComputer();

        press(GameAction.DOWN, GameAction.CONFIRM, GameAction.CONFIRM);

        assertTrue(saves.exists(2));
        assertFalse(saves.exists(1));
        assertEquals(List.of(2), thumbnails.captured);
        assertEquals(List.of(GameText.GAME_SAVED.text()), events.notices);
        assertEquals(2, game.saves().currentSlot());
    }

    // Overwriting starts on No: a quick double Enter does not lose the other game
    @Test
    void aTakenSlotAsksToOverwriteWithNoSelected() {
        game.saves().save(1);
        thumbnails.captured.clear();
        useTheComputer();

        press(GameAction.CONFIRM);
        assertEquals(GameText.OVERWRITE_QUESTION.formatted(1), game.ui().dialogue());
        assertEquals(SaveInput.NO, game.ui().selectedOption);

        press(GameAction.CONFIRM);
        assertEquals(GameState.SLOTS, game.ui().state());
        assertEquals(List.of(), thumbnails.captured);

        press(GameAction.CONFIRM, GameAction.LEFT, GameAction.CONFIRM);
        assertEquals(List.of(1), thumbnails.captured);
    }

    @Test
    void noOrEscapeGoBackToTheListOnTheSameSlot() {
        useTheComputer();
        press(GameAction.DOWN, GameAction.DOWN, GameAction.CONFIRM, GameAction.RIGHT, GameAction.CONFIRM);
        assertEquals(GameState.SLOTS, game.ui().state());
        assertEquals(2, game.ui().selectedOption);

        press(GameAction.CONFIRM, GameAction.MENU);
        assertEquals(GameState.SLOTS, game.ui().state());

        assertFalse(saves.exists(3));
    }

    @Test
    void backInTheListGoesBackToPlaying() {
        useTheComputer();

        press(GameAction.MENU);

        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void whenSavingFailsThePlayerIsToldAndKeepsPlaying() {
        saves.broken = true;
        useTheComputer();

        press(GameAction.CONFIRM, GameAction.CONFIRM);

        assertEquals(List.of(GameText.SAVE_FAILED.text()), events.dialogues);
        assertEquals(List.of(), thumbnails.captured);
    }

    @Test
    void clickingYesSaves() {
        useTheComputer();
        press(GameAction.CONFIRM);
        game.ui().selectedOption = SaveInput.NO;
        game.ui().addOptionArea(SaveInput.YES, new Box(700, 300, 60, 30));

        input.pointer.add(new PointerEvent(PointerEvent.Type.CLICK, 710, 310));
        dispatcher.processPendingInput();

        assertTrue(saves.exists(1));
    }
}
