package domain.model.geometry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BoxTest {

    private final Box box = new Box(10, 20, 30, 40);

    @Test
    void rightAndBottomAreTheFirstPixelsOutside() {
        assertEquals(40, box.right());
        assertEquals(60, box.bottom());
    }

    @Test
    void movedByKeepsTheSizeAndDoesNotChangeTheOriginal() {
        assertEquals(new Box(15, 17, 30, 40), box.movedBy(5, -3));
        assertEquals(new Box(10, 20, 30, 40), box);
    }

    @Test
    void resizedKeepsTheCorner() {
        assertEquals(new Box(10, 20, 36, 36), box.resized(36, 36));
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0, 11, 21, true",    // overlaps the top-left pixel
            "39, 59, 5, 5, true",    // overlaps the bottom-right pixel
            "20, 30, 1, 1, true",    // inside
            "0, 0, 10, 100, false",  // touches the left edge only
            "40, 20, 5, 5, false",   // touches the right edge only
            "10, 60, 30, 5, false",  // touches the bottom edge only
            "100, 100, 5, 5, false" })
    void intersectsOnlyWhenTheyShareAPixel(int x, int y, int width, int height, boolean expected) {
        Box other = new Box(x, y, width, height);
        assertEquals(expected, box.intersects(other));
        assertEquals(expected, other.intersects(box));
    }

    @Test
    void anEmptyBoxNeverIntersects() {
        assertTrue(Box.EMPTY.isEmpty());
        assertFalse(new Box(20, 30, 0, 10).intersects(box));
        assertFalse(box.intersects(new Box(20, 30, 10, 0)));
    }

    @Test
    void negativeSizesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Box(0, 0, -1, 5));
        assertThrows(IllegalArgumentException.class, () -> box.resized(5, -1));
    }

    @Test
    void containsIncludesTheLeftAndTopEdgesOnly() {
        Box box = new Box(10, 20, 30, 40);

        assertTrue(box.contains(10, 20));
        assertTrue(box.contains(39, 59));
        assertFalse(box.contains(40, 30));
        assertFalse(box.contains(20, 60));
        assertFalse(box.contains(9, 30));
    }
}
