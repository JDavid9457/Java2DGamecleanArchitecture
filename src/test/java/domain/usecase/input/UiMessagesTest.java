package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The messages on screen: the same one never piles up and there are never too many. */
class UiMessagesTest {

    private final UiStateUseCase ui = new UiStateUseCase();

    @Test
    void theSameMessageShowsOnlyOnce() {
        for (int i = 0; i < 20; i++) {
            ui.addMessage("Out of bullets!");
        }

        assertEquals(List.of("Out of bullets!"), ui.getMessages());
    }

    @Test
    void repeatingAMessageMovesItToTheEnd() {
        ui.addMessage("A");
        ui.addMessage("B");
        ui.addMessage("A");

        assertEquals(List.of("B", "A"), ui.getMessages());
    }

    @Test
    void atMostFiveMessagesAtOnce() {
        for (int i = 0; i < 9; i++) {
            ui.addMessage("+$" + i);
        }

        assertEquals(List.of("+$4", "+$5", "+$6", "+$7", "+$8"), ui.getMessages());
    }
}
