package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * Title screen: New Game / Load Game / Options / Quit. Works with the keys
 * and with the mouse: pointing at an option selects it, clicking chooses it.
 */
public class TitleInput extends StateInput {

    // Options of the main menu
    public static final int NEW_GAME = 0;
    public static final int LOAD_GAME = 1;
    public static final int OPTIONS = 2;
    public static final int QUIT = 3;

    public TitleInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        moveMenuCursor(action, QUIT, false);
        skipLoadWithoutSaves(action);

        if (action == GameAction.CONFIRM) {
            choose(game.ui.selectedOption);
        }
    }

    // Pointing selects silently, like the keys on this screen
    @Override
    public void handlePointer(PointerEvent event) {
        if (pointAtOption(event, false)) {
            handle(GameAction.CONFIRM);
        }
    }

    private void choose(int option) {
        switch (option) {
            case NEW_GAME -> startGame();
            case LOAD_GAME -> openLoadList();
            case OPTIONS -> OptionsInput.open(game.ui, GameState.TITLE);
            case QUIT -> game.quit();
            default -> {
                // No other options
            }
        }
    }

    // Without saved games LOAD GAME is gray: the cursor jumps over it
    private void skipLoadWithoutSaves(GameAction action) {
        if (game.ui.selectedOption == LOAD_GAME && !game.saves().anySaved()) {
            moveMenuCursor(action, QUIT, false);
        }
    }

    private void openLoadList() {
        if (game.saves().anySaved()) {
            SlotsInput.openToLoad(game);
        }
    }

    // A new game always starts from zero, also after ending or failing to load another one
    private void startGame() {
        game.restart();
        game.ui.changeState(GameState.PLAY);
        game.audio.playMusic(SoundId.MAIN_THEME);
    }
}
