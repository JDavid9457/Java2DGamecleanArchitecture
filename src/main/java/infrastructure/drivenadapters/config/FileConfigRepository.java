package infrastructure.drivenadapters.config;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameSettings;
import domain.model.game.Volume;
import domain.model.game.Volumes;
import domain.model.game.WindowSize;
import domain.model.game.gateway.ConfigRepository;
import domain.model.text.Language;

/**
 * Keeps the settings in a small text file, one per line:
 * <pre>
 * On        (full screen: On / Off)
 * 6         (music volume, 0..10)
 * 6         (sound effect volume, 0..10)
 * 960x576   (window size)
 * es        (language: en / es)
 * </pre>
 * Files from older versions have no window size or language line; they get the default ones.
 */
public class FileConfigRepository implements ConfigRepository {

    private static final System.Logger LOG = System.getLogger(FileConfigRepository.class.getName());

    private static final String FULL_SCREEN_ON = "On";
    private static final String FULL_SCREEN_OFF = "Off";
    private static final int FULL_SCREEN_LINE = 0;
    private static final int MUSIC_VOLUME_LINE = 1;
    private static final int SOUND_EFFECT_VOLUME_LINE = 2;
    private static final int WINDOW_SIZE_LINE = 3;
    private static final int LANGUAGE_LINE = 4;

    private final Path file;

    /**
     * @param file where the settings are stored, not null
     * @throws NullPointerException if file is null
     */
    public FileConfigRepository(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    @Override
    public GameSettings load() {
        if (!Files.exists(file)) {
            return GameSettings.DEFAULTS;
        }
        try {
            return read();
        } catch (TechnicalException e) {
            // Broken settings are not worth stopping the game: log it and start with the defaults
            LOG.log(Level.WARNING, e.getMessage(), e.getCause());
            return GameSettings.DEFAULTS;
        }
    }

    // Throws TechnicalException SETTINGS_NOT_READ if the file cannot be read or its content is not valid
    private GameSettings read() {
        try {
            return parse(Files.readAllLines(file, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            throw new TechnicalException(TechnicalErrorMessage.SETTINGS_NOT_READ, file.toString(), e);
        }
    }

    // Throws IllegalArgumentException / IndexOutOfBoundsException if the content is not valid
    private static GameSettings parse(List<String> lines) {
        boolean fullScreen = FULL_SCREEN_ON.equals(lines.get(FULL_SCREEN_LINE).trim());
        Volume musicVolume = new Volume(Integer.parseInt(lines.get(MUSIC_VOLUME_LINE).trim()));
        Volume soundEffectVolume = new Volume(Integer.parseInt(lines.get(SOUND_EFFECT_VOLUME_LINE).trim()));
        WindowSize windowSize = lines.size() > WINDOW_SIZE_LINE
                ? WindowSize.parse(lines.get(WINDOW_SIZE_LINE))
                : WindowSize.DEFAULT;
        Language language = lines.size() > LANGUAGE_LINE ? Language.parse(lines.get(LANGUAGE_LINE)) : Language.DEFAULT;
        return new GameSettings(fullScreen, windowSize, new Volumes(musicVolume, soundEffectVolume), language);
    }

    @Override
    public void save(GameSettings settings) {
        Objects.requireNonNull(settings, "settings");
        List<String> lines = List.of(
                settings.fullScreen() ? FULL_SCREEN_ON : FULL_SCREEN_OFF,
                String.valueOf(settings.volumes().music().level()),
                String.valueOf(settings.volumes().effects().level()),
                settings.windowSize().code(),
                settings.language().code());
        try {
            write(lines);
        } catch (TechnicalException e) {
            // The game goes on; only the new settings are lost
            LOG.log(Level.ERROR, e.getMessage(), e.getCause());
        }
    }

    // Throws TechnicalException SETTINGS_NOT_SAVED if the file cannot be written
    private void write(List<String> lines) {
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.SETTINGS_NOT_SAVED, file.toString(), e);
        }
    }
}
