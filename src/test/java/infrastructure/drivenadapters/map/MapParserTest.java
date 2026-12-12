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
        int[][] tiles = MapParser.parse(new StringReader("1 2 3\n4 5 6\n"), 3, 2);

        assertArrayEquals(new int[] { 1, 4 }, tiles[0]);
        assertArrayEquals(new int[] { 2, 5 }, tiles[1]);
        assertArrayEquals(new int[] { 3, 6 }, tiles[2]);
    }

    @Test
    void ignoresExtraSpacesColumnsAndRows() throws IOException {
        int[][] tiles = MapParser.parse(new StringReader("  7   8 99 \n9 10 99\n99 99 99\n"), 2, 2);

        assertEquals(7, tiles[0][0]);
        assertEquals(10, tiles[1][1]);
    }

    @Test
    void tooFewRowsIsAnError() {
        assertThrows(TechnicalException.class, () -> MapParser.parse(new StringReader("1 2\n"), 2, 2));
    }

    @Test
    void tooFewColumnsIsAnError() {
        assertThrows(TechnicalException.class, () -> MapParser.parse(new StringReader("1\n2\n"), 2, 2));
    }

    @Test
    void nonNumberIsAnError() {
        assertThrows(TechnicalException.class, () -> MapParser.parse(new StringReader("1 x\n"), 2, 1));
    }

    @Test
    void contractRejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> MapParser.parse(null, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> MapParser.parse(new StringReader("1"), 0, 1));
    }
}
