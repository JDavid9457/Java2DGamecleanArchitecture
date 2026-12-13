package infrastructure.drivenadapters.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileSaveGameRepositoryTest {

    @TempDir
    Path folder;

    private FileSaveGameRepository repository() {
        return new FileSaveGameRepository(folder.resolve("saves"));
    }

    private static SaveGame aGame() {
        SaveSection player = new SaveSection()
                .putInt("coins", 77).putString("direction", "LEFT").putBoolean("invincible", false)
                .putStrings("titles", List.of("hero"))
                .putSections("inventory", List.of(new SaveSection().putString("id", "KEY")))
                .putSections("quests", List.of());
        return new SaveGame(1, Map.of("player", player, "meta", new SaveSection().putString("savedAt", "now")));
    }

    @Test
    void aFreeSlotHasNothing() {
        assertFalse(repository().exists(1));
        assertEquals(Optional.empty(), repository().load(1));
    }

    @Test
    void aSavedGameComesBackWithEveryValue() {
        repository().save(2, aGame());

        SaveSection player = repository().load(2).orElseThrow().section("player");

        assertTrue(repository().exists(2));
        assertEquals(77, player.getInt("coins", 0));
        assertEquals("LEFT", player.getString("direction", ""));
        assertFalse(player.getBoolean("invincible", true));
        assertEquals(List.of("hero"), player.getStrings("titles"));
        assertEquals("KEY", player.getSections("inventory").get(0).getString("id", ""));
        assertTrue(player.has("quests"));
        assertEquals(1, repository().load(2).orElseThrow().version());
    }

    @Test
    void theFileIsReadableJsonAndNoTemporaryFileIsLeft() throws IOException {
        repository().save(1, aGame());

        String text = Files.readString(folder.resolve("saves/slot1.json"));
        assertTrue(text.contains("\"checksum\""));
        assertTrue(text.contains("\"coins\": 77"));
        assertFalse(Files.exists(folder.resolve("saves/slot1.json.tmp")));
    }

    @Test
    void savingAgainReplacesTheGame() {
        repository().save(1, aGame());
        repository().save(1, new SaveGame(1, Map.of("player", new SaveSection().putInt("coins", 5))));

        assertEquals(5, repository().load(1).orElseThrow().section("player").getInt("coins", 0));
    }

    // Someone gives themselves 9999 coins with a text editor
    @Test
    void aFileChangedByHandIsDamaged() throws IOException {
        repository().save(1, aGame());
        Path file = folder.resolve("saves/slot1.json");
        Files.writeString(file, Files.readString(file).replace("\"coins\": 77", "\"coins\": 9999"));

        TechnicalException error = assertThrows(TechnicalException.class, () -> repository().load(1));

        assertEquals(TechnicalErrorMessage.SAVE_DAMAGED, error.error());
    }

    @Test
    void aBrokenFileIsDamaged() throws IOException {
        Files.createDirectories(folder.resolve("saves"));
        Path file = folder.resolve("saves/slot1.json");
        FileSaveGameRepository repository = repository();

        for (String text : List.of("", "not json at all", "[1, 2]", "{\"game\": {}}", "{\"checksum\": \"x\"}")) {
            Files.writeString(file, text);
            TechnicalException error = assertThrows(TechnicalException.class, () -> repository.load(1), text);
            assertEquals(TechnicalErrorMessage.SAVE_DAMAGED, error.error(), text);
        }
    }

    @Test
    void whenTheFolderCannotBeCreatedTheGameIsNotSaved() throws IOException {
        Path notAFolder = Files.createFile(folder.resolve("saves"));
        FileSaveGameRepository repository = new FileSaveGameRepository(notAFolder);
        SaveGame game = aGame();

        TechnicalException error = assertThrows(TechnicalException.class, () -> repository.save(1, game));

        assertEquals(TechnicalErrorMessage.SAVE_NOT_WRITTEN, error.error());
    }

    @Test
    void contractRejectsBadArguments() {
        FileSaveGameRepository repository = repository();
        assertThrows(NullPointerException.class, () -> new FileSaveGameRepository(null));
        assertThrows(NullPointerException.class, () -> repository.save(1, null));
        assertThrows(IllegalArgumentException.class, () -> repository.load(0));
    }
}
