package infrastructure.drivenadapters.window;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class LetterboxTest {

    private static final int GAME_WIDTH = 960;
    private static final int GAME_HEIGHT = 576;

    @Test
    void samePanelShapeFillsThePanel() {
        assertEquals(new Rectangle(0, 0, 640, 384), Letterbox.fit(640, 384, GAME_WIDTH, GAME_HEIGHT));
    }

    @Test
    void widerPanelGetsBarsAtTheSides() {
        // 16:9 screen: the picture is 1080 high and 1800 wide, 60 px bar on each side
        assertEquals(new Rectangle(60, 0, 1800, 1080), Letterbox.fit(1920, 1080, GAME_WIDTH, GAME_HEIGHT));
    }

    @Test
    void tallerPanelGetsBarsAboveAndBelow() {
        // 4:3 screen: the picture is 1024 wide and 614 high, centred
        assertEquals(new Rectangle(0, 77, 1024, 614), Letterbox.fit(1024, 768, GAME_WIDTH, GAME_HEIGHT));
    }

    @Test
    void panelWithNoSizeGivesAnEmptyArea() {
        assertEquals(0, Letterbox.fit(0, 0, GAME_WIDTH, GAME_HEIGHT).width);
    }

    @Test
    void badSizesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Letterbox.fit(-1, 100, GAME_WIDTH, GAME_HEIGHT));
        assertThrows(IllegalArgumentException.class, () -> Letterbox.fit(100, 100, 0, GAME_HEIGHT));
    }

    @Test
    void aPointOfTheScaledPictureIsTurnedIntoGamePixels() {
        Rectangle picture = Letterbox.fit(1920, 1080, GAME_WIDTH, GAME_HEIGHT);

        assertEquals(Optional.of(new Point(0, 0)), Letterbox.toGame(new Point(60, 0), picture, GAME_WIDTH, GAME_HEIGHT));
        assertEquals(Optional.of(new Point(480, 288)),
                Letterbox.toGame(new Point(960, 540), picture, GAME_WIDTH, GAME_HEIGHT));
    }

    @Test
    void aPointOnTheBlackBarsIsNotInTheGame() {
        Rectangle picture = Letterbox.fit(1920, 1080, GAME_WIDTH, GAME_HEIGHT);

        assertEquals(Optional.empty(), Letterbox.toGame(new Point(30, 500), picture, GAME_WIDTH, GAME_HEIGHT));
        assertEquals(Optional.empty(), Letterbox.toGame(new Point(1900, 500), picture, GAME_WIDTH, GAME_HEIGHT));
    }
}
