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
 * Sound page: the music and sound effect volumes. It opens from the options
 * window, and "Back" (or ESC) returns to it.
 *
 * Keys: UP / DOWN choose the row, LEFT / RIGHT change its volume.
 * Mouse: pointing selects a row, a volume bar is set by clicking or dragging
 * on it, and clicking "Back" leaves.
 */
public class SoundInput extends StateInput {

    // Rows of the page (ui.selectedOption)
    public static final int MUSIC_ROW = 0;
    public static final int SOUND_EFFECT_ROW = 1;
    public static final int BACK_ROW = 2;

    public SoundInput(GameContext game) {
        super(game);
    }

    /**
     * Opens the Sound page on its first row.
     *
     * @param ui the UI state to change, not null
     * @throws NullPointerException if ui is null
     */
    public static void open(UiState ui) {
        Objects.requireNonNull(ui, "ui");
        ui.changeState(GameState.SOUND);
        ui.selectedOption = MUSIC_ROW;
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            back();
            return;
        }
        moveMenuCursor(action, BACK_ROW, true);

        if (action == GameAction.LEFT || action == GameAction.RIGHT) {
            changeVolume(game.ui.selectedOption, action == GameAction.RIGHT ? 1 : -1);
        }
        if (action == GameAction.CONFIRM && game.ui.selectedOption == BACK_ROW) {
            back();
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        switch (event.type()) {
            case RELEASE -> game.ui.grabbedSlider = null;
            case DRAG -> dragSlider(event);
            default -> pointAtPage(event);
        }
    }

    // A click on a volume bar grabs it (any other click lets go of it);
    // the rows work as on the other menus
    private void pointAtPage(PointerEvent event) {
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
        int row = slider.option();
        game.ui.selectedOption = row;
        int current = row == MUSIC_ROW
                ? game.settings.musicVolume().level()
                : game.settings.soundEffectVolume().level();
        changeVolume(row, slider.levelAt(x, Volume.MAX) - current);
    }

    private void changeVolume(int row, int delta) {
        boolean changed = false;
        if (row == MUSIC_ROW) {
            changed = game.settings.changeMusicVolume(delta);
        } else if (row == SOUND_EFFECT_ROW) {
            changed = game.settings.changeSoundEffectVolume(delta);
        }
        // The click is heard at the new volume, so the player knows how loud it is
        if (changed) {
            game.audio.playSoundEffect(SoundId.CURSOR);
        }
    }

    // The cursor goes back to the "Sound" option of the options window
    private void back() {
        game.ui.grabbedSlider = null;
        game.ui.changeState(GameState.OPTIONS);
        game.ui.selectedOption = OptionsInput.SOUND_ROW;
    }
}
