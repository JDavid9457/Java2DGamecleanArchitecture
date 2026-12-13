package infrastructure.drivenadapters.ui;

import java.util.Objects;

import domain.model.game.SoundId;
import domain.model.gateways.AudioPort;
import domain.model.gateways.GameEvents;
import domain.usecase.GameState;
import domain.usecase.input.UiState;
import domain.usecase.text.GameText;

/** Shows the game events on screen (through the UI state) and plays them through the audio port. */
public class ScreenGameEvents implements GameEvents {

    // On the game over screen no option is selected until the player moves the cursor
    private static final int NO_OPTION = -1;

    private final UiState ui;
    private final AudioPort audio;

    /**
     * @throws NullPointerException if an argument is null
     */
    public ScreenGameEvents(UiState ui, AudioPort audio) {
        this.ui = Objects.requireNonNull(ui, "ui");
        this.audio = Objects.requireNonNull(audio, "audio");
    }

    @Override
    public void showMessage(String text) {
        ui.addMessage(Objects.requireNonNull(text, "text"));
    }

    @Override
    public void showDialogue(String text) {
        ui.currentDialogue = Objects.requireNonNull(text, "text");
        ui.gameState = GameState.DIALOGUE;
    }

    @Override
    public void playSound(SoundId sound) {
        audio.playSoundEffect(Objects.requireNonNull(sound, "sound"));
    }

    @Override
    public void gameOver() {
        ui.gameState = GameState.GAME_OVER;
        ui.selectedOption = NO_OPTION;
        audio.stopMusic();
        audio.playSoundEffect(SoundId.GAME_OVER);
    }

    @Override
    public void openTrade() {
        ui.gameState = GameState.TRADE;
    }

    // The question goes in the dialogue box; "Yes" is selected first
    @Override
    public void openSaveMenu() {
        ui.currentDialogue = GameText.SAVE_QUESTION;
        ui.selectedOption = 0;
        ui.gameState = GameState.SAVE;
    }
}
