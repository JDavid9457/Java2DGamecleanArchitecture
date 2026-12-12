package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * Graphics page: full screen on/off and the window size (LEFT/RIGHT).
 * It opens from the title screen and from the options window, and "Back"
 * (or ESC) returns to where it was opened from.
 */
public class GraphicsInput extends StateInput {

    // Rows of the page (ui.selectedOption)
    public static final int FULL_SCREEN_ROW = 0;
    public static final int WINDOW_SIZE_ROW = 1;
    public static final int BACK_ROW = 2;

    public GraphicsInput(GameContext game) {
        super(game);
    }

    /**
     * Opens the Graphics page.
     *
     * @param ui   the UI state to change, not null
     * @param from the state "Back" returns to: TITLE or OPTIONS
     * @throws IllegalArgumentException if from is another state
     */
    public static void open(UiState ui, GameState from) {
        if (from != GameState.TITLE && from != GameState.OPTIONS) {
            throw new IllegalArgumentException("Graphics opens only from TITLE or OPTIONS, not " + from);
        }
        ui.graphicsReturnState = from;
        ui.gameState = GameState.GRAPHICS;
        ui.selectedOption = FULL_SCREEN_ROW;
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            back();
            return;
        }
        moveMenuCursor(action, BACK_ROW, true);

        if (game.ui.selectedOption == WINDOW_SIZE_ROW && (action == GameAction.LEFT || action == GameAction.RIGHT)) {
            changeWindowSize(action == GameAction.RIGHT ? 1 : -1);
        }
        if (action == GameAction.CONFIRM) {
            confirm();
        }
    }

    private void changeWindowSize(int steps) {
        if (game.settings.changeWindowSize(steps)) {
            game.audio.playSoundEffect(SoundId.CURSOR);
        }
    }

    private void confirm() {
        switch (game.ui.selectedOption) {
            case FULL_SCREEN_ROW:
                game.settings.toggleFullScreen();
                game.audio.playSoundEffect(SoundId.CURSOR);
                break;
            case WINDOW_SIZE_ROW:
                // ENTER also works: one size bigger, or back to the smallest after the biggest
                if (!game.settings.changeWindowSize(1)) {
                    game.settings.changeWindowSize(-game.settings.windowSize().ordinal());
                }
                game.audio.playSoundEffect(SoundId.CURSOR);
                break;
            case BACK_ROW:
                back();
                break;
            default:
                break;
        }
    }

    // The cursor goes back to the "Graphics" option of the menu it came from
    private void back() {
        GameState returnState = game.ui.graphicsReturnState;
        game.ui.gameState = returnState;
        game.ui.selectedOption = returnState == GameState.TITLE ? TitleInput.GRAPHICS : OptionsInput.GRAPHICS_ROW;
    }
}
