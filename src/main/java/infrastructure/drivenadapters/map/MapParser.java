package infrastructure.drivenadapters.map;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Objects;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;

/**
 * Reads a map written as rows of tile numbers separated by spaces:
 * <pre>
 * 10 10 41 41
 * 10 26 26 41
 * </pre>
 * Extra rows or columns in the file are ignored.
 */
public final class MapParser {

    // Tile numbers are separated by one or more spaces
    private static final String SEPARATOR = "\\s+";

    private MapParser() {
    }

    /**
     * @param source  the map text, not null (it is not closed)
     * @param columns columns to read, &gt;= 1
     * @param rows    rows to read, &gt;= 1
     * @return tile numbers indexed as [column][row]
     * @throws NullPointerException     if source is null
     * @throws IllegalArgumentException if columns or rows is less than 1
     * @throws TechnicalException       MAP_INVALID if the text has fewer rows/columns or a value is not a number
     * @throws IOException              if the text cannot be read
     */
    public static int[][] parse(Reader source, int columns, int rows) throws IOException {
        Objects.requireNonNull(source, "source");
        if (columns < 1 || rows < 1) {
            throw new IllegalArgumentException("Map size must be at least 1x1 but was " + columns + "x" + rows);
        }

        BufferedReader reader = new BufferedReader(source);
        int[][] tiles = new int[columns][rows];
        for (int row = 0; row < rows; row++) {
            readRow(reader.readLine(), row, tiles);
        }
        return tiles;
    }

    private static void readRow(String line, int row, int[][] tiles) {
        if (line == null) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID, "fewer than " + tiles[0].length + " rows");
        }
        String[] numbers = line.trim().split(SEPARATOR);
        if (numbers.length < tiles.length) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID,
                    "row " + row + " has " + numbers.length + " columns, expected " + tiles.length);
        }
        for (int col = 0; col < tiles.length; col++) {
            tiles[col][row] = parseNumber(numbers[col], col, row);
        }
    }

    private static int parseNumber(String text, int col, int row) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID,
                    "not a tile number at column " + col + ", row " + row + ": " + text, e);
        }
    }
}
