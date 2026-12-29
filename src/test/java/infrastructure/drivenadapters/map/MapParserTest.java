package infrastructure.drivenadapters.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.StringReader;

import domain.model.exceptions.TechnicalException;
import org.junit.jupiter.api.Test;

class MapParserTest {

    @Test
    void readsTileNumbersAsColumnThenRow() throws IOException {
        int[][] tiles = MapParser.parse(new StringReader("1 2 3\n4 5 6\n"));

        assertArrayEquals(new int[] { 1, 4 }, tiles[0]);
        assertArrayEquals(new int[] { 2, 5 }, tiles[1]);
        assertArrayEquals(new int[] { 3, 6 }, tiles[2]);
    }

    @Test
    void theMapIsAsBigAsTheTextIgnoringExtraSpacesAndEmptyLines() throws IOException {
        int[][] tiles = MapParser.parse(new StringReader("  7   8 \n\n9 10\n"));

        assertEquals(2, tiles.length);
        assertEquals(2, tiles[0].length);
        assertEquals(7, tiles[0][0]);
        assertEquals(10, tiles[1][1]);
    }

    @Test
    void rowsOfDifferentWidthsAreAnError() {
        assertThrows(TechnicalException.class, () -> MapParser.parse(new StringReader("1 2\n3\n")));
    }

    @Test
    void anEmptyMapIsAnError() {
        assertThrows(TechnicalException.class, () -> MapParser.parse(new StringReader("\n\n")));
    }

    @Test
    void nonNumberIsAnError() {
        assertThrows(TechnicalException.class, () -> MapParser.parse(new StringReader("1 x\n")));
    }

    @Test
    void contractRejectsNull() {
        assertThrows(NullPointerException.class, () -> MapParser.parse(null));
    }
}
