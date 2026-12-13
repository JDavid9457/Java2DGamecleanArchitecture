package domain.usecase.input;

import java.util.ArrayList;
import java.util.List;

import domain.model.exceptions.BusinessException;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.save.SlotSummary;
import domain.usecase.GameContext;
import domain.usecase.GameState;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.text.GameText;

/**
 * The list of saved games: the slots and Back. From the title screen,
 * choosing a slot loads its game; from a save point, it saves the game there.
 * Works with the keys and with the mouse.
 */
public class SlotsInput extends StateInput {

    /** Option of the Back row, under the slots (the slots are options 0..SLOTS-1). */
    public static final int BACK = SaveGameUseCase.SLOTS;

    public SlotsInput(GameContext game) {
        super(game);
    }

    /** Opens the list to load a game, from the title screen; the cursor on the last game played. */
    public static void openToLoad(GameContext game) {
        open(game, false);
    }

    /** Opens the list to choose where to save, at a save point; the cursor on the current game's slot. */
    public static void openToSave(GameContext game) {
        open(game, true);
    }

    private static void open(GameContext game, boolean toSave) {
        game.ui.slots = game.saves().summaries();
        game.ui.choosingSlotToSave = toSave;
        game.ui.selectedOption = game.saves().currentSlot() - 1;
        game.ui.gameState = GameState.SLOTS;
    }

    @Override
    public void handle(GameAction action) {
        moveMenuCursor(action, BACK, true);
        if (action == GameAction.CONFIRM) {
            confirm();
        } else if (action == GameAction.MENU) {
            back();
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        if (pointAtOption(event, true)) {
            confirm();
        }
    }

    private void confirm() {
        int option = game.ui.selectedOption;
        if (option == BACK) {
            back();
        } else if (game.ui.choosingSlotToSave) {
            save(option + 1);
        } else if (game.ui.slots.get(option).canLoad()) {
            load(option + 1);
        }
    }

    // If saving fails the player is told and keeps playing; the old save stays as it was
    private void save(int slot) {
        try {
            game.saves().save(slot);
            game.audio.playSoundEffect(SoundId.POWER_UP);
            game.events.showDialogue(GameText.GAME_SAVED);
        } catch (TechnicalException e) {
            game.events.showDialogue(GameText.SAVE_FAILED);
        }
    }

    // A save that fails while loading may leave the game half loaded: it starts again clean
    private void load(int slot) {
        try {
            game.saves().load(slot);
            game.ui.gameState = GameState.PLAY;
            game.audio.playMusic(SoundId.MAIN_THEME);
        } catch (BusinessException | TechnicalException e) {
            game.restart();
            game.ui.slots = game.saves().summaries();
            markDamaged(slot);
        }
    }

    private void markDamaged(int slot) {
        List<SlotSummary> slots = new ArrayList<>(game.ui.slots);
        slots.set(slot - 1, SlotSummary.damaged(slot));
        game.ui.slots = List.copyOf(slots);
    }

    private void back() {
        if (game.ui.choosingSlotToSave) {
            game.ui.selectedOption = 0;
            game.ui.gameState = GameState.PLAY;
        } else {
            game.ui.selectedOption = TitleInput.LOAD_GAME;
            game.ui.gameState = GameState.TITLE;
        }
    }
}
