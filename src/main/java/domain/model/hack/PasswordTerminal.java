package domain.model.hack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * The memory of a machine on a screen: two columns of meaningless signs, with
 * the words that may be the password lost among them, and a few hints: signs
 * between &lt; and &gt;. Choosing a word tries it; choosing a hint takes away
 * a wrong word.
 */
public class PasswordTerminal {

    /** Columns of signs. */
    public static final int COLUMNS = 2;
    /** Lines of each column. */
    public static final int ROWS = 11;
    /** Signs of each line. */
    public static final int LINE_LENGTH = 15;
    /** Hints among the signs. */
    public static final int HINTS = 2;
    private static final int HINT_SIGNS = 3;
    private static final String SIGNS = "!#$%&*+-/:;=?@";
    private static final char REMOVED = '.';
    private static final int NO_WORD = -1;

    /**
     * Something that can be chosen.
     *
     * @param text   the word, or the signs of the hint
     * @param word   its place among the words of the puzzle; negative if it is a hint
     * @param column 0 to {@link #COLUMNS} - 1
     * @param row    0 to {@link #ROWS} - 1
     * @param offset signs of the line before it, &gt;= 0
     */
    public record Entry(String text, int word, int column, int row, int offset) {

        /** @return true if it is a hint, not a word */
        public boolean isHint() {
            return word < 0;
        }
    }

    private final PasswordPuzzle puzzle;
    private final RandomGenerator random;
    private final List<Entry> entries;
    private final List<String> lines = new ArrayList<>();
    private final List<Integer> chosen = new ArrayList<>();

    /**
     * @param puzzle the words and the password, not null; its words and the hints must fit, one a line
     * @param random where each thing is, not null
     */
    public PasswordTerminal(PasswordPuzzle puzzle, RandomGenerator random) {
        this.puzzle = Objects.requireNonNull(puzzle, "puzzle");
        this.random = Objects.requireNonNull(random, "random");
        this.entries = scatter();
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            lines.add(signs(LINE_LENGTH));
        }
        entries.forEach(this::write);
    }

    // Words and hints mixed, as many in each column, each on a line of its own, from top to bottom
    private List<Entry> scatter() {
        List<Integer> words = new ArrayList<>(IntStream.range(0, puzzle.words().size()).boxed().toList());
        words.addAll(Collections.nCopies(HINTS, NO_WORD));
        Collections.shuffle(words, Random.from(random));
        int perColumn = Math.ceilDiv(words.size(), COLUMNS);
        List<Entry> scattered = new ArrayList<>();
        for (int column = 0; column < COLUMNS; column++) {
            List<Integer> here = words.subList(column * perColumn, Math.min(words.size(), (column + 1) * perColumn));
            List<Integer> rows = someRows(here.size());
            for (int i = 0; i < here.size(); i++) {
                scattered.add(entry(here.get(i), column, rows.get(i)));
            }
        }
        return List.copyOf(scattered);
    }

    private List<Integer> someRows(int count) {
        List<Integer> rows = new ArrayList<>(IntStream.range(0, ROWS).boxed().toList());
        Collections.shuffle(rows, Random.from(random));
        return rows.subList(0, count).stream().sorted().toList();
    }

    private Entry entry(int word, int column, int row) {
        String text = word < 0 ? "<" + signs(HINT_SIGNS) + ">" : puzzle.words().get(word);
        return new Entry(text, word, column, row, random.nextInt(LINE_LENGTH - text.length() + 1));
    }

    private String signs(int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.append(SIGNS.charAt(random.nextInt(SIGNS.length())));
        }
        return text.toString();
    }

    private void write(Entry entry) {
        int line = entry.column() * ROWS + entry.row();
        String before = lines.get(line);
        lines.set(line, before.substring(0, entry.offset()) + entry.text()
                + before.substring(entry.offset() + entry.text().length()));
    }

    /**
     * The player chooses a word, to try it as the password, or a hint. One already used changes nothing.
     *
     * @param entry its place in {@link #entries()}
     * @return how it is going now
     */
    public PuzzleStatus choose(int entry) {
        Entry picked = entries.get(entry);
        if (isUsed(entry) || puzzle.status() != PuzzleStatus.RUNNING) {
            return puzzle.status();
        }
        chosen.add(entry);
        if (picked.isHint()) {
            puzzle.ruleOut(random);
            return puzzle.status();
        }
        return puzzle.guess(picked.word());
    }

    /** @return true if it was already chosen, or it is a word that a hint took away */
    public boolean isUsed(int entry) {
        return chosen.contains(entry) || !entries.get(entry).isHint() && puzzle.isTried(entries.get(entry).word());
    }

    /** @return what can be chosen, column by column and from top to bottom */
    public List<Entry> entries() {
        return entries;
    }

    /** @return what has been chosen up to now, in order, as places in {@link #entries()} */
    public List<Integer> chosen() {
        return List.copyOf(chosen);
    }

    /**
     * @param column 0 to {@link #COLUMNS} - 1
     * @param row    0 to {@link #ROWS} - 1
     * @return the {@link #LINE_LENGTH} signs of that line; what was taken away is a row of dots
     */
    public String line(int column, int row) {
        String line = lines.get(column * ROWS + row);
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            boolean gone = isUsed(i) && (entry.isHint() || !chosen.contains(i));
            if (gone && entry.column() == column && entry.row() == row) {
                return line.replace(entry.text(), String.valueOf(REMOVED).repeat(entry.text().length()));
            }
        }
        return line;
    }

    /** @return the words, the password and the mistakes left */
    public PasswordPuzzle puzzle() {
        return puzzle;
    }
}
