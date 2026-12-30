package infrastructure.drivenadapters.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import domain.model.game.GameSettings;
import domain.model.game.Volume;
import domain.model.game.Volumes;
import domain.model.game.WindowSize;
import domain.model.game.gateway.ConfigRepository;
import domain.model.text.Language;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileConfigRepositoryTest {

    @TempDir
    Path folder;

    @Test
    void savedSettingsAreLoadedBack() {
        ConfigRepository repository = new FileConfigRepository(folder.resolve("config.txt"));
        GameSettings settings = new GameSettings(true, WindowSize.SMALL, new Volumes(new Volume(1), new Volume(10)), Language.ENGLISH);

        repository.save(settings);

        assertEquals(settings, repository.load());
    }

    @Test
    void writesOneSettingPerLine() throws IOException {
        Path file = folder.resolve("config.txt");
        new FileConfigRepository(file).save(new GameSettings(false, WindowSize.LARGE, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH));

        assertEquals(List.of("Off", "2", "4", "1120x672", "en"), Files.readAllLines(file));
    }

    @Test
    void aFileFromTheOriginalGameGetsTheDefaultWindowSize() throws IOException {
        Path file = folder.resolve("config.txt");
        Files.write(file, List.of("On", "2", "4"));

        assertEquals(new GameSettings(true, WindowSize.DEFAULT, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH), new FileConfigRepository(file).load());
    }

    @Test
    void anUnknownWindowSizeGivesDefaults() throws IOException {
        Path file = folder.resolve("config.txt");
        Files.write(file, List.of("On", "2", "4", "123x45"));

        assertEquals(GameSettings.DEFAULTS, new FileConfigRepository(file).load());
    }

    @Test
    void missingFileGivesDefaults() {
        ConfigRepository repository = new FileConfigRepository(folder.resolve("does-not-exist.txt"));
        assertEquals(GameSettings.DEFAULTS, repository.load());
    }

    @Test
    void corruptFileGivesDefaults() throws IOException {
        Path file = folder.resolve("config.txt");
        Files.write(file, List.of("On", "loud"));

        assertEquals(GameSettings.DEFAULTS, new FileConfigRepository(file).load());
    }

    @Test
    void outOfRangeVolumeGivesDefaults() throws IOException {
        Path file = folder.resolve("config.txt");
        Files.write(file, List.of("On", "11", "3"));

        assertEquals(GameSettings.DEFAULTS, new FileConfigRepository(file).load());
    }

    @Test
    void contractRejectsNulls() {
        assertThrows(NullPointerException.class, () -> new FileConfigRepository(null));
        ConfigRepository repository = new FileConfigRepository(folder.resolve("config.txt"));
        assertThrows(NullPointerException.class, () -> repository.save(null));
    }

    @Test
    void theLanguageIsKept(@TempDir Path other) {
        ConfigRepository repository = new FileConfigRepository(other.resolve("config.txt"));
        Volumes volumes = new Volumes(new Volume(1), new Volume(2));
        repository.save(new GameSettings(false, WindowSize.SMALL, volumes, Language.SPANISH));

        assertEquals(Language.SPANISH, repository.load().language());
    }
}
