package domain.usecase.input;

import java.util.Objects;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * Options menu: moving the cursor, changing volume and choosing options.
 * It opens from the title screen and during the game, and leaving it (ESC or
 * "Back") returns to where it was opened from. "End Game" makes no sense on
 * the title screen, so there the cursor skips it.
 */
public class OptionsInput extends StateInput {

    // Pages of the options window (ui.subState)
    public static final int TOP_MENU = 0;
    public static final int CONTROLS = 1;
    public static final int END_GAME_CONFIRMATION = 2;

    // Rows of the top menu (ui.selectedOption)
    public static final int GRAPHICS_ROW = 0;
    public static final int MUSIC_ROW = 1;
    public static final int SOUND_EFFECT_ROW = 2;
    public static final int CONTROLS_ROW = 3;
    public static final int END_GAME_ROW = 4;
    public static final int BACK_ROW = 5;

    // Rows of the end game confirmation
    public static final int YES = 0;
    public static final int NO = 1;

    public OptionsInput(GameContext game) {
        super(game);
    }

    /**
     * Opens the options window on its first page.
     *
     * @param ui   the UI state to change, not null
     * @param from where leaving the window returns to: TITLE or PLAY
     * @throws NullPointerException     if ui is null
     * @throws IllegalArgumentException if from is another state
     */
    public static void open(UiState ui, GameState from) {
        Objects.requireNonNull(ui, "ui");
        if (from != GameState.TITLE && from != GameState.PLAY) {
            throw new IllegalArgumentException("Options opens only from TITLE or PLAY, not " + from);
        }
        ui.optionsReturnState = from;
        ui.gameState = GameState.OPTIONS;
        ui.subState = TOP_MENU;
        ui.selectedOption = GRAPHICS_ROW;
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            close();
            return;
        }

        moveMenuCursor(action, lastOption(), true);
        skipHiddenRow(action);

        if (game.ui.subState == TOP_MENU && (action == GameAction.LEFT || action == GameAction.RIGHT)) {
            changeVolume(action == GameAction.RIGHT ? 1 : -1);
        }

        if (action == GameAction.CONFIRM) {
            confirm();
        }
    }

    private int lastOption() {
        switch (game.ui.subState) {
            case TOP_MENU:
                return BACK_ROW;
            case END_GAME_CONFIRMATION:
                return NO;
            default:
                return 0; // Pages with only a "Back" option
        }
    }

    // On the title screen there is no game to end: jump over that row
    private void skipHiddenRow(GameAction action) {
        boolean onHiddenRow = game.ui.subState == TOP_MENU && game.ui.selectedOption == END_GAME_ROW;
        if (onHiddenRow && game.ui.optionsOverTitle()) {
            game.ui.selectedOption += action == GameAction.UP ? -1 : 1;
        }
    }

    // Back where the window was opened from; on the title, on its "Options" option
    private void close() {
        GameState returnState = game.ui.optionsReturnState;
        game.ui.gameState = returnState;
        game.ui.subState = TOP_MENU;
        game.ui.selectedOption = returnState == GameState.TITLE ? TitleInput.OPTIONS : 0;
    }

    private void changeVolume(int delta) {
        boolean changed = false;

        if (game.ui.selectedOption == MUSIC_ROW) {
            changed = game.settings.changeMusicVolume(delta);
        } else if (game.ui.selectedOption == SOUND_EFFECT_ROW) {
            changed = game.settings.changeSoundEffectVolume(delta);
        }

        // The click is heard at the new volume, so the player knows how loud it is
        if (changed) {
            game.audio.playSoundEffect(SoundId.CURSOR);
        }
    }

    private void confirm() {
        switch (game.ui.subState) {
            case TOP_MENU:
                confirmTopMenu();
                break;
            case CONTROLS:
                game.ui.subState = TOP_MENU;
                game.ui.selectedOption = CONTROLS_ROW;
                break;
            case END_GAME_CONFIRMATION:
                confirmEndGame();
                break;
        }
    }

    private void confirmTopMenu() {
        switch (game.ui.selectedOption) {
            case GRAPHICS_ROW:
                GraphicsInput.open(game.ui);
                break;
            case CONTROLS_ROW:
                game.ui.subState = CONTROLS;
                game.ui.selectedOption = 0;
                break;
            case END_GAME_ROW:
                game.ui.subState = END_GAME_CONFIRMATION;
                game.ui.selectedOption = 0;
                break;
            case BACK_ROW:
                close();
                break;
        }
    }

    private void confirmEndGame() {
        if (game.ui.selectedOption == YES) {
            game.ui.subState = TOP_MENU;
            game.ui.gameState = GameState.TITLE;
        } else if (game.ui.selectedOption == NO) {
            game.ui.subState = TOP_MENU;
            game.ui.selectedOption = END_GAME_ROW;
        }
    }
}
