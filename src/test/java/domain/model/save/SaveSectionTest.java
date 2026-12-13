package domain.model.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SaveSectionTest {

    @Test
    void valuesComeBackWithTheirType() {
        SaveSection section = new SaveSection()
                .putInt("life", 6).putString("map", "WORLD").putBoolean("cut", true)
                .putStrings("keys", List.of("a", "b"))
                .putSections("items", List.of(new SaveSection().putString("id", "KEY")));

        assertEquals(6, section.getInt("life", 0));
        assertEquals("WORLD", section.getString("map", ""));
        assertTrue(section.getBoolean("cut", false));
        assertEquals(List.of("a", "b"), section.getStrings("keys"));
        assertEquals("KEY", section.getSections("items").get(0).getString("id", ""));
    }

    // An older save has no "stamina": the game must still load it
    @Test
    void missingValuesGiveTheDefault() {
        SaveSection section = new SaveSection();

        assertEquals(10, section.getInt("stamina", 10));
        assertEquals("none", section.getString("map", "none"));
        assertFalse(section.has("stamina"));
        assertEquals(List.of(), section.getSections("items"));
    }

    @Test
    void valuesOfAnotherTypeGiveTheDefault() {
        SaveSection section = new SaveSection().putString("life", "a lot").putStrings("items", List.of("x"));

        assertEquals(6, section.getInt("life", 6));
        assertEquals(List.of(), section.getSections("items"));
    }

    @Test
    void valuesKeepTheirOrderAndCannotBeChangedFromOutside() {
        SaveSection section = new SaveSection().putInt("b", 2).putInt("a", 1);

        assertEquals(List.of("b", "a"), List.copyOf(section.values().keySet()));
        Map<String, Object> values = section.values();
        assertThrows(UnsupportedOperationException.class, () -> values.put("c", 3));
    }

    @Test
    void contractRejectsBadArguments() {
        SaveSection section = new SaveSection();
        assertThrows(IllegalArgumentException.class, () -> section.putInt(" ", 1));
        assertThrows(IllegalArgumentException.class, () -> section.putInt(null, 1));
        assertThrows(NullPointerException.class, () -> section.putString("map", null));
    }

    @Test
    void aSaveGameGivesAnEmptySectionForAPartItDoesNotHave() {
        SaveGame game = new SaveGame(1, Map.of());

        assertFalse(game.section("player").has("level"));
        assertThrows(IllegalArgumentException.class, () -> new SaveGame(0, Map.of()));
    }
}
