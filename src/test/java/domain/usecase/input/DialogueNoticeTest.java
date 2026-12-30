package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.GameState;
import org.junit.jupiter.api.Test;

/** A notice ("Checkpoint saved.") closes by itself; a normal dialogue waits for Enter. */
class DialogueNoticeTest {

    private final UiStateUseCase ui = new UiStateUseCase();

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            ui.updateDialogue();
        }
    }

    @Test
    void aNoticeClosesByItselfWhenItsTimeIsOver() {
        ui.openDialogue("Checkpoint saved.", 90);

        frames(89);
        assertEquals(GameState.DIALOGUE, ui.state());
        assertEquals("Checkpoint saved.", ui.dialogue());

        frames(1);
        assertEquals(GameState.PLAY, ui.state());
    }

    @Test
    void aNormalDialogueWaitsForEnter() {
        ui.openDialogue("Hello, lad.", 0);

        frames(1000);

        assertEquals(GameState.DIALOGUE, ui.state());
    }

    // Enter closed the notice early: a dialogue opened later must not close by itself
    @Test
    void closingANoticeEarlyForgetsItsTime() {
        ui.openDialogue("Checkpoint saved.", 90);
        frames(10);
        ui.closeDialogue();

        ui.changeState(GameState.PLAY);
        ui.openDialogue("Hello, lad.", 0);
        frames(200);

        assertEquals(GameState.DIALOGUE, ui.state());
    }

    @Test
    void contractRejectsBadArguments() {
        assertThrows(NullPointerException.class, () -> ui.openDialogue(null, 0));
        assertThrows(IllegalArgumentException.class, () -> ui.openDialogue("x", -1));
    }
}
