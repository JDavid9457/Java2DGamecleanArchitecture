package infrastructure.entrypoints.mouse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Point;
import java.util.Optional;

import domain.model.game.PointerEvent;
import org.junit.jupiter.api.Test;

class MouseHandlerTest {

    // A panel twice the game size, with a 100 px bar on the left
    private final MouseHandler mouse = new MouseHandler(point -> point.x < 100
            ? Optional.empty()
            : Optional.of(new Point((point.x - 100) / 2, point.y / 2)));

    @Test
    void eventsAreKeptInGamePixelsInOrder() {
        mouse.record(PointerEvent.Type.MOVE, new Point(300, 200));
        mouse.record(PointerEvent.Type.CLICK, new Point(500, 400));

        assertEquals(new PointerEvent(PointerEvent.Type.MOVE, 100, 100), mouse.poll());
        assertEquals(new PointerEvent(PointerEvent.Type.CLICK, 200, 200), mouse.poll());
        assertNull(mouse.poll());
    }

    @Test
    void eventsOnTheBlackBarsAreIgnored() {
        mouse.record(PointerEvent.Type.CLICK, new Point(50, 200));

        assertNull(mouse.poll());
    }

    @Test
    void contractRejectsNulls() {
        assertThrows(NullPointerException.class, () -> new MouseHandler(null));
    }
}
