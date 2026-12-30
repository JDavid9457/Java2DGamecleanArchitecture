package infrastructure.drivenadapters.ui;

import java.util.Objects;

import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.game.Volume;
import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.GameEvents;
import domain.usecase.input.UiStateUseCase;

/** Shows the game events on screen (through the UI state) and plays them through the audio port. */
public class ScreenGameEvents implements GameEvents {

    // A notice stays 1.5 seconds (90 frames at 60 FPS)
    private static final int NOTICE_FRAMES = 90;

    // On the game over screen no option is selected until the player moves the cursor
    private static final int NO_OPTION = -1;

    private final UiStateUseCase ui;
    private final AudioPort audio;

    /**
     * @throws NullPointerException if an argument is null
     */
    public ScreenGameEvents(UiStateUseCase ui, AudioPort audio) {
        this.ui = Objects.requireNonNull(ui, "ui");
        this.audio = Objects.requireNonNull(audio, "audio");
    }

    @Override
    public void showMessage(String text) {
        ui.addMessage(Objects.requireNonNull(text, "text"));
    }

    @Override
    public void showDialogue(String text) {
        ui.openDialogue(text, 0);
    }

    @Override
    public void showNotice(String text) {
        ui.openDialogue(text, NOTICE_FRAMES);
    }

    @Override
    public void playSound(SoundId sound) {
        audio.playSoundEffect(Objects.requireNonNull(sound, "sound"));
    }

    @Override
    public void playSoundFrom(SoundId sound, double tiles) {
        audio.playSoundEffect(Objects.requireNonNull(sound, "sound"), Volume.heardFrom(tiles));
    }

    @Override
    public void gameOver() {
        ui.changeState(GameState.GAME_OVER);
        ui.selectedOption = NO_OPTION;
        audio.stopMusic();
        audio.playSoundEffect(SoundId.GAME_OVER);
    }

    @Override
    public void openTrade() {
        ui.changeState(GameState.TRADE);
    }
}
