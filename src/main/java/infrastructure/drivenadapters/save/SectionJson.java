package infrastructure.drivenadapters.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import domain.model.save.SaveSection;

/**
 * Turns a {@link SaveSection} into a JSON object and back. Reading is
 * tolerant like the section itself: a value of a type a section cannot keep
 * is left out, and the part that reads it gets its default.
 */
final class SectionJson {

    private SectionJson() {
    }

    static JsonObject toJson(SaveSection section) {
        JsonObject json = new JsonObject();
        for (Map.Entry<String, Object> entry : section.values().entrySet()) {
            json.add(entry.getKey(), valueToJson(entry.getValue()));
        }
        return json;
    }

    static SaveSection fromJson(JsonObject json) {
        SaveSection section = new SaveSection();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            readValue(section, entry.getKey(), entry.getValue());
        }
        return section;
    }

    // A section only keeps ints, texts, booleans and lists of texts or sections
    private static JsonElement valueToJson(Object value) {
        if (value instanceof Integer number) {
            return new JsonPrimitive(number);
        }
        if (value instanceof Boolean flag) {
            return new JsonPrimitive(flag);
        }
        if (value instanceof List<?> list) {
            JsonArray array = new JsonArray();
            list.forEach(element -> array.add(valueToJson(element)));
            return array;
        }
        if (value instanceof SaveSection nested) {
            return toJson(nested);
        }
        return new JsonPrimitive(String.valueOf(value));
    }

    private static void readValue(SaveSection section, String key, JsonElement value) {
        if (value.isJsonArray()) {
            readList(section, key, value.getAsJsonArray());
        } else if (value.isJsonPrimitive()) {
            readPrimitive(section, key, value.getAsJsonPrimitive());
        }
        // null and nested objects outside a list are not kept by sections: left out
    }

    private static void readPrimitive(SaveSection section, String key, JsonPrimitive value) {
        if (value.isBoolean()) {
            section.putBoolean(key, value.getAsBoolean());
        } else if (value.isString()) {
            section.putString(key, value.getAsString());
        } else if (isInt(value)) {
            section.putInt(key, value.getAsInt());
        }
    }

    // A list of only texts or only objects; an empty one is kept (it means "none")
    private static void readList(SaveSection section, String key, JsonArray array) {
        List<String> texts = new ArrayList<>();
        List<SaveSection> sections = new ArrayList<>();
        for (JsonElement element : array) {
            if (element.isJsonObject()) {
                sections.add(fromJson(element.getAsJsonObject()));
            } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                texts.add(element.getAsString());
            } else {
                return;
            }
        }
        if (texts.isEmpty()) {
            section.putSections(key, sections);
        } else if (sections.isEmpty()) {
            section.putStrings(key, texts);
        }
    }

    private static boolean isInt(JsonPrimitive value) {
        if (!value.isNumber()) {
            return false;
        }
        double number = value.getAsDouble();
        return number == Math.rint(number) && number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE;
    }
}
