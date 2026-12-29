package infrastructure.drivenadapters.map;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;

/**
 * Reads a map written as rows of tile numbers separated by spaces:
 * <pre>
 * 10 10 41 41
 * 10 26 26 41
 * </pre>
 * The map is as wide as its first row and as high as its rows; every row
 * must have the same number of tiles. Empty lines are skipped.
 */
public final class MapParser {

    // Tile numbers are separated by one or more spaces
    private static final String SEPARATOR = "\\s+";

    private MapParser() {
    }

    /**
     * @param source the map text, not null (it is not closed)
     * @return tile numbers indexed as [column][row]
     * @throws NullPointerException if source is null
     * @throws TechnicalException   MAP_INVALID if there are no rows, rows of different widths or a value is not a number
     * @throws IOException          if the text cannot be read
     */
    public static int[][] parse(Reader source) throws IOException {
        Objects.requireNonNull(source, "source");
        List<int[]> rows = new ArrayList<>();
        BufferedReader reader = new BufferedReader(source);
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            if (!line.isBlank()) {
                rows.add(readRow(line, rows.size()));
            }
        }
        if (rows.isEmpty()) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID, "the map has no rows");
        }
        return byColumn(rows);
    }

    private static int[] readRow(String line, int row) {
        String[] numbers = line.trim().split(SEPARATOR);
        int[] tiles = new int[numbers.length];
        for (int col = 0; col < numbers.length; col++) {
            tiles[col] = parseNumber(numbers[col], col, row);
        }
        return tiles;
    }

    // The file is written row by row; the game uses [column][row]
    private static int[][] byColumn(List<int[]> rows) {
        int columns = rows.get(0).length;
        int[][] tiles = new int[columns][rows.size()];
        for (int row = 0; row < rows.size(); row++) {
            int[] line = rows.get(row);
            if (line.length != columns) {
                throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID,
                        "row " + row + " has " + line.length + " columns, expected " + columns);
            }
            for (int col = 0; col < columns; col++) {
                tiles[col][row] = line[col];
            }
        }
        return tiles;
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
