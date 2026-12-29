package domain.model.text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * The words of one language. There is one in use at a time for the whole
 * game, like the language of a computer: {@link #use} changes it. Immutable.
 */
public final class Phrasebook {

    // The game loop and the window read it from different threads
    private static volatile Phrasebook current = new Phrasebook(Map.of());

    private final Map<String, List<String>> phrases;

    /**
     * @param texts the words of each key, not null; those of "KEY.1", "KEY.2"...
     *              are the lines of KEY
     */
    public Phrasebook(Map<String, String> texts) {
        Map<String, TreeMap<Integer, String>> found = new HashMap<>();
        texts.forEach((key, words) -> {
            int dot = key.indexOf('.');
            String name = dot < 0 ? key : key.substring(0, dot);
            int number = dot < 0 ? 0 : Integer.parseInt(key.substring(dot + 1));
            found.computeIfAbsent(name, any -> new TreeMap<>()).put(number, words);
        });
        phrases = new HashMap<>();
        found.forEach((name, lines) -> phrases.put(name, List.copyOf(lines.values())));
    }

    /** @return the one in use, never null */
    public static Phrasebook current() {
        return current;
    }

    /** From now on everything is read in this one. */
    public static void use(Phrasebook phrasebook) {
        current = Objects.requireNonNull(phrasebook, "phrasebook");
    }

    /** @return the lines of that text; its own name if it has no words, so that it is easy to find */
    public List<String> lines(String name) {
        List<String> lines = phrases.get(name);
        return lines == null ? List.of(name) : lines;
    }
}
