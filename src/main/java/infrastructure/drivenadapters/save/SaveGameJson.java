package infrastructure.drivenadapters.save;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;

/**
 * The text of a save file: the game as JSON, signed with a checksum so a
 * file edited by hand or broken is noticed instead of loaded.
 *
 * <pre>
 * {
 *   "checksum": "9f2c...",
 *   "game": { "version": 1, "sections": { "meta": {...}, "player": {...}, "world": {...} } }
 * }
 * </pre>
 *
 * The checksum is an HMAC-SHA256 of the "game" part. The key is inside the
 * game, so it does not stop a determined cheater; it stops casual edits and
 * catches damaged files.
 */
final class SaveGameJson {

    private static final String CHECKSUM = "checksum";
    private static final String GAME = "game";
    private static final String VERSION = "version";
    private static final String SECTIONS = "sections";
    private static final String ALGORITHM = "HmacSHA256";
    private static final byte[] KEY = "blue-boy-adventure/save/v1".getBytes(StandardCharsets.UTF_8);
    // Compact, for the checksum: the same game always gives the same text
    private static final Gson COMPACT = new Gson();
    // Indented, for the file: easy to read
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();

    private SaveGameJson() {
    }

    /** @return the whole file text for the game */
    static String write(SaveGame game) {
        JsonObject body = gameToJson(game);
        JsonObject file = new JsonObject();
        file.addProperty(CHECKSUM, checksum(body));
        file.add(GAME, body);
        return PRETTY.toJson(file);
    }

    /**
     * @param text   the file text
     * @param source where it comes from, for the error message
     * @return the game in the file text
     * @throws TechnicalException SAVE_DAMAGED if the text is not a save, its
     *         checksum does not match or its content is impossible
     */
    static SaveGame read(String text, String source) {
        try {
            JsonElement root = JsonParser.parseString(text);
            if (!root.isJsonObject()) {
                throw damaged(source, "not a save file");
            }
            JsonObject body = objectAt(root.getAsJsonObject(), GAME, source);
            String expected = textAt(root.getAsJsonObject(), CHECKSUM, source);
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    checksum(body).getBytes(StandardCharsets.UTF_8))) {
                throw damaged(source, "checksum does not match: changed by hand?");
            }
            return gameFromJson(body, source);
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new TechnicalException(TechnicalErrorMessage.SAVE_DAMAGED, source, e);
        }
    }

    private static JsonObject gameToJson(SaveGame game) {
        JsonObject sections = new JsonObject();
        // Sections in a fixed order, so the same game always gives the same file
        game.sections().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> sections.add(entry.getKey(), SectionJson.toJson(entry.getValue())));
        JsonObject body = new JsonObject();
        body.addProperty(VERSION, game.version());
        body.add(SECTIONS, sections);
        return body;
    }

    // Throws IllegalArgumentException (from SaveGame) if the version is less than 1
    private static SaveGame gameFromJson(JsonObject body, String source) {
        Map<String, SaveSection> sections = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : objectAt(body, SECTIONS, source).entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                throw damaged(source, "section " + entry.getKey() + " is not an object");
            }
            sections.put(entry.getKey(), SectionJson.fromJson(entry.getValue().getAsJsonObject()));
        }
        JsonElement version = body.get(VERSION);
        if (version == null || !version.isJsonPrimitive() || !version.getAsJsonPrimitive().isNumber()) {
            throw damaged(source, "no version");
        }
        return new SaveGame(version.getAsInt(), sections);
    }

    private static JsonObject objectAt(JsonObject parent, String key, String source) {
        JsonElement value = parent.get(key);
        if (value == null || !value.isJsonObject()) {
            throw damaged(source, "no " + key);
        }
        return value.getAsJsonObject();
    }

    private static String textAt(JsonObject parent, String key, String source) {
        JsonElement value = parent.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw damaged(source, "no " + key);
        }
        return value.getAsString();
    }

    private static TechnicalException damaged(String source, String why) {
        return new TechnicalException(TechnicalErrorMessage.SAVE_DAMAGED, source + ": " + why);
    }

    private static String checksum(JsonObject body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(KEY, ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(COMPACT.toJson(body).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            // Every Java runtime has HmacSHA256: this cannot happen
            throw new IllegalStateException(ALGORITHM + " is not available", e);
        }
    }
}
