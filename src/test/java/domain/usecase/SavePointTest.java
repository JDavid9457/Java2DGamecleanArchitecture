package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.PointerEvent;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.SaveInput;
import domain.usecase.input.UiState;
import domain.usecase.item.Item;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.text.GameText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The old computer on the map: facing it, Enter asks whether to save, and Yes saves. */
class SavePointTest {

    private static final int TILE = 48;
    private static final int STOPPED_BELOW = 32;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Saves saves = new FakePorts.Saves();
    private final FakePorts.Events events = new FakePorts.Events();
    private final FakePorts.Thumbnails thumbnails = new FakePorts.Thumbnails();
    private final GameContext game = GameContext.create(
            new GameDimensions(TILE, new GridSize(20, 12), new GridSize(50, 50)),
            new GamePorts(new FakePorts.Audio(), new StoragePorts(new FakePorts.Maps(), saves, thumbnails), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display())),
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
        for (Item item : game.world.objects[0]) {
            if (item != null && item.id() == ItemId.SAVE_POINT) {
                return item;
            }
        }
        throw new AssertionError("No save point on the world map");
    }

    @Test
    void enterInFrontOfTheComputerAsksToSaveInsteadOfSwinging() {
        Player player = game.player();
        Item computer = savePoint();
        player.worldX = computer.worldX;
        // Where the player stops when walking up to it: the feet (the solid area) touch its bottom
        player.worldY = computer.worldY + STOPPED_BELOW;
        player.direction = Direction.UP;
        player.enterPressed = true;

        player.update();

        assertTrue(events.saveMenuOpened);
        assertFalse(player.attacking);
        assertEquals(computer.worldY + STOPPED_BELOW, player.worldY);
    }

    @Test
    void theComputerIsSolidAndCannotBeTaken() {
        Item computer = savePoint();

        assertTrue(computer.collision);
        assertFalse(computer.pickUp(game.player()));
    }

    @Test
    void yesOpensTheListToChooseWhereToSave() {
        game.ui.gameState = GameState.SAVE;

        press(GameAction.CONFIRM);

        assertEquals(GameState.SLOTS, game.ui.gameState);
        assertTrue(game.ui.choosingSlotToSave);
        assertEquals(0, game.ui.selectedOption);
        assertEquals(SaveGameUseCase.SLOTS, game.ui.slots.size());
    }

    @Test
    void choosingASlotSavesThereTakesItsPictureAndSaysSo() {
        game.ui.gameState = GameState.SAVE;

        press(GameAction.CONFIRM, GameAction.DOWN, GameAction.CONFIRM);

        assertTrue(saves.exists(2));
        assertFalse(saves.exists(1));
        assertEquals(List.of(2), thumbnails.captured);
        assertEquals(List.of(GameText.GAME_SAVED), events.dialogues);
        assertEquals(2, game.saves().currentSlot());
    }

    @Test
    void backInTheListGoesBackToPlaying() {
        game.ui.gameState = GameState.SAVE;

        press(GameAction.CONFIRM, GameAction.MENU);

        assertEquals(GameState.PLAY, game.ui.gameState);
        assertFalse(saves.exists(1));
    }

    @Test
    void noOrEscapeGoBackToPlayingWithoutSaving() {
        game.ui.gameState = GameState.SAVE;
        press(GameAction.DOWN, GameAction.CONFIRM);
        assertEquals(GameState.PLAY, game.ui.gameState);

        game.ui.gameState = GameState.SAVE;
        press(GameAction.MENU);
        assertEquals(GameState.PLAY, game.ui.gameState);

        assertFalse(saves.exists(1));
    }

    @Test
    void whenSavingFailsThePlayerIsToldAndKeepsPlaying() {
        saves.broken = true;
        game.ui.gameState = GameState.SAVE;

        press(GameAction.CONFIRM, GameAction.CONFIRM);

        assertEquals(List.of(GameText.SAVE_FAILED), events.dialogues);
        assertEquals(List.of(), thumbnails.captured);
    }

    @Test
    void clickingYesOpensTheList() {
        game.ui.gameState = GameState.SAVE;
        game.ui.selectedOption = SaveInput.NO;
        game.ui.addOptionArea(SaveInput.YES, new Box(700, 300, 60, 30));

        input.pointer.add(new PointerEvent(PointerEvent.Type.CLICK, 710, 310));
        dispatcher.processPendingInput();

        assertEquals(GameState.SLOTS, game.ui.gameState);
    }
}
