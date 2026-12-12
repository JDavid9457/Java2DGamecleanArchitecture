package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/** Options menu: moving the cursor, changing volume and choosing options. */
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

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            game.ui.gameState = GameState.PLAY;
        }

        moveMenuCursor(action, lastOption(), true);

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
                GraphicsInput.open(game.ui, GameState.OPTIONS);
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
                game.ui.gameState = GameState.PLAY;
                game.ui.selectedOption = 0;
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
