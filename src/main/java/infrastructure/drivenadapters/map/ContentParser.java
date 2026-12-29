package infrastructure.drivenadapters.map;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.Placement;

/**
 * Reads what is on a map, one thing per line: its kind, its name and its
 * tile (column and row). Empty lines and lines starting with # are skipped.
 * <pre>
 * # The old man waits on the road
 * NPC     OLD_MAN      21 21
 * MONSTER GREEN_SLIME  23 36
 * </pre>
 */
public final class ContentParser {

    private static final String COMMENT = "#";
    private static final String SEPARATOR = "\\s+";
    private static final int FIELDS = 4;

    private ContentParser() {
    }

    /**
     * @param source the content text, not null (it is not closed)
     * @param name   where it comes from, for the error message
     * @return the placements, in order; unmodifiable
     * @throws TechnicalException MAP_INVALID if a line is badly written; MAP_NOT_READABLE if it cannot be read
     */
    public static List<Placement> parse(Reader source, String name) {
        List<Placement> placements = new ArrayList<>();
        BufferedReader reader = new BufferedReader(source);
        try {
            int number = 0;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                number++;
                String text = line.strip();
                if (!text.isEmpty() && !text.startsWith(COMMENT)) {
                    placements.add(placement(text, name + " line " + number));
                }
            }
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_NOT_READABLE, name, e);
        }
        return List.copyOf(placements);
    }

    private static Placement placement(String text, String where) {
        String[] fields = text.split(SEPARATOR);
        if (fields.length != FIELDS) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID, where + ": expected KIND NAME COL ROW");
        }
        try {
            Placement.Kind kind = Placement.Kind.valueOf(fields[0].toUpperCase(Locale.ROOT));
            return new Placement(kind, fields[1].toUpperCase(Locale.ROOT),
                    Integer.parseInt(fields[2]), Integer.parseInt(fields[3]));
        } catch (IllegalArgumentException e) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID, where + ": " + text, e);
        }
    }
}
