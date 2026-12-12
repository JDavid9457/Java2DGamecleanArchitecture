package domain.usecase.input;

import java.util.Objects;
import java.util.Optional;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.game.Volume;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * Options menu: moving the cursor, changing volume and choosing options.
 * It opens from the title screen and during the game, and leaving it (ESC or
 * "Back") returns to where it was opened from. "End Game" makes no sense on
 * the title screen, so there the cursor skips it.
 *
 * With the mouse: pointing at a row selects it, clicking chooses it, and a
 * volume bar is set by clicking or dragging on it.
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

    @Override
    public void handlePointer(PointerEvent event) {
        switch (event.type()) {
            case RELEASE -> game.ui.grabbedSlider = null;
            case DRAG -> dragSlider(event);
            default -> pointAtMenu(event);
        }
    }

    // A click on a volume bar grabs it (any other click lets go of it);
    // anything else works as on the other menus
    private void pointAtMenu(PointerEvent event) {
        Optional<MenuArea> slider = clickedArea(event, MenuArea.Kind.SLIDER);
        if (event.isClick()) {
            game.ui.grabbedSlider = slider.orElse(null);
        }
        if (slider.isPresent()) {
            setVolumeAt(slider.get(), event.x());
        } else if (pointAtOption(event, true)) {
            handle(GameAction.CONFIRM);
        }
    }

    // While the button is held, the grabbed bar follows the pointer, even outside it
    private void dragSlider(PointerEvent event) {
        if (game.ui.grabbedSlider != null) {
            setVolumeAt(game.ui.grabbedSlider, event.x());
        }
    }

    // The volume of the bar's row becomes the one under the pointer
    private void setVolumeAt(MenuArea slider, int x) {
        game.ui.selectedOption = slider.option();
        int target = slider.levelAt(x, Volume.MAX);
        int current = slider.option() == MUSIC_ROW
                ? game.settings.musicVolume().level()
                : game.settings.soundEffectVolume().level();
        changeVolume(target - current);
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
        game.ui.grabbedSlider = null;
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
