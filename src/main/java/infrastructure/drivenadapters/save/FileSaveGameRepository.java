package infrastructure.drivenadapters.save;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.save.gateway.SaveGameRepository;
import domain.model.save.SaveGame;

/**
 * Keeps each saved game in its own JSON file inside a folder:
 * {@code slot1.json}, {@code slot2.json}... (see {@link SaveGameJson} for
 * what is inside).
 *
 * Saving writes a temporary file first and then puts it in place of the old
 * one, so if the game or the computer stops halfway the previous save is
 * still there.
 */
public class FileSaveGameRepository implements SaveGameRepository {

    private static final String FILE_PREFIX = "slot";
    private static final String FILE_EXTENSION = ".json";
    private static final String TEMPORARY_EXTENSION = ".tmp";

    private final Path folder;

    /**
     * @param folder where the save files go; created on the first save. Not null
     * @throws NullPointerException if folder is null
     */
    public FileSaveGameRepository(Path folder) {
        this.folder = Objects.requireNonNull(folder, "folder");
    }

    /** @throws IllegalArgumentException if the slot is less than 1 */
    @Override
    public boolean exists(int slot) {
        return Files.isRegularFile(fileOf(slot));
    }

    /** @throws IllegalArgumentException if the slot is less than 1 */
    @Override
    public Optional<SaveGame> load(int slot) {
        Path file = fileOf(slot);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        return Optional.of(SaveGameJson.read(readText(file), file.toString()));
    }

    /** @throws IllegalArgumentException if the slot is less than 1 */
    @Override
    public void save(int slot, SaveGame game) {
        Objects.requireNonNull(game, "game");
        Path file = fileOf(slot);
        Path temporary = file.resolveSibling(file.getFileName() + TEMPORARY_EXTENSION);
        try {
            Files.createDirectories(folder);
            Files.writeString(temporary, SaveGameJson.write(game), StandardCharsets.UTF_8);
            replace(temporary, file);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.SAVE_NOT_WRITTEN, file.toString(), e);
        }
    }

    // In one step where the disk allows it, so nobody ever sees a half-written save
    private static void replace(Path temporary, Path file) throws IOException {
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String readText(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.SAVE_NOT_READ, file.toString(), e);
        }
    }

    private Path fileOf(int slot) {
        if (slot < 1) {
            throw new IllegalArgumentException("slot must be >= 1 but was " + slot);
        }
        return folder.resolve(FILE_PREFIX + slot + FILE_EXTENSION);
    }
}
