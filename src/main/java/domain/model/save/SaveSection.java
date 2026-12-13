package domain.model.save;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The saved data of one part of the game (the player, the world...): named
 * values of a few simple types. Reading is tolerant: a value that is
 * missing, or of another type, gives the default the caller passes. That way
 * old save files keep loading when new values are added.
 *
 * Kept types: int, String, boolean, list of strings and list of sections.
 */
public final class SaveSection {

    private final Map<String, Object> values = new LinkedHashMap<>();

    /** @throws IllegalArgumentException if key is null or blank */
    public SaveSection putInt(String key, int value) {
        values.put(requireKey(key), value);
        return this;
    }

    /** @throws IllegalArgumentException if key is null or blank; NullPointerException if value is null */
    public SaveSection putString(String key, String value) {
        values.put(requireKey(key), Objects.requireNonNull(value, "value"));
        return this;
    }

    /** @throws IllegalArgumentException if key is null or blank */
    public SaveSection putBoolean(String key, boolean value) {
        values.put(requireKey(key), value);
        return this;
    }

    /** @throws IllegalArgumentException if key is null or blank; NullPointerException if a value is null */
    public SaveSection putStrings(String key, List<String> value) {
        values.put(requireKey(key), List.copyOf(value));
        return this;
    }

    /** @throws IllegalArgumentException if key is null or blank; NullPointerException if a value is null */
    public SaveSection putSections(String key, List<SaveSection> value) {
        values.put(requireKey(key), List.copyOf(value));
        return this;
    }

    /** @return true if a value was saved under the key */
    public boolean has(String key) {
        return values.containsKey(key);
    }

    /** @return the int saved under the key, or {@code otherwise} if there is none */
    public int getInt(String key, int otherwise) {
        return values.get(key) instanceof Integer value ? value : otherwise;
    }

    /** @return the text saved under the key, or {@code otherwise} if there is none */
    public String getString(String key, String otherwise) {
        return values.get(key) instanceof String value ? value : otherwise;
    }

    /** @return the boolean saved under the key, or {@code otherwise} if there is none */
    public boolean getBoolean(String key, boolean otherwise) {
        return values.get(key) instanceof Boolean value ? value : otherwise;
    }

    /** @return the texts saved under the key; empty if there are none */
    public List<String> getStrings(String key) {
        return listOf(key, String.class);
    }

    /** @return the sections saved under the key; empty if there are none */
    public List<SaveSection> getSections(String key) {
        return listOf(key, SaveSection.class);
    }

    /**
     * @return every value, in the order they were put, for the adapter that
     *         writes the file; read-only
     */
    public Map<String, Object> values() {
        return Collections.unmodifiableMap(values);
    }

    // A list with an element of another type is treated as missing
    private <T> List<T> listOf(String key, Class<T> type) {
        if (!(values.get(key) instanceof List<?> list)) {
            return List.of();
        }
        for (Object element : list) {
            if (!type.isInstance(element)) {
                return List.of();
            }
        }
        return list.stream().map(type::cast).toList();
    }

    private static String requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("A saved value needs a name");
        }
        return key;
    }
}
