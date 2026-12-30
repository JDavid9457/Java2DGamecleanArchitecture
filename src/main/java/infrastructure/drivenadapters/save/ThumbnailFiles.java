package infrastructure.drivenadapters.save;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.System.Logger.Level;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import javax.imageio.ImageIO;

import domain.model.save.gateway.SaveThumbnails;

/**
 * The picture of each saved game: a small PNG next to its JSON file
 * ({@code slot1.png}...).
 *
 * The world is drawn on the game thread (so the picture matches the save),
 * then it is shrunk and written on a background thread, one at a time, so
 * the game does not stop. A picture that cannot be written is only logged.
 */
public class ThumbnailFiles implements SaveThumbnails {

    /** Size of the pictures: the game screen 6 times smaller. */
    public static final int WIDTH = 160;
    public static final int HEIGHT = 96;

    private static final System.Logger LOG = System.getLogger(ThumbnailFiles.class.getName());
    private static final String FILE_PREFIX = "slot";
    private static final String FILE_EXTENSION = ".png";
    private static final String TEMPORARY_EXTENSION = ".tmp";
    private static final String FORMAT = "png";

    private final Path folder;
    private final Supplier<BufferedImage> world;
    // One writer thread: two saves in a row are written in order. Daemon: it does not keep the game open
    private final ExecutorService writer = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "save-thumbnails");
        thread.setDaemon(true);
        return thread;
    });
    // Pictures already read, with the time of their file: read again only when the file changes
    private final Map<Integer, Cached> cache = new HashMap<>();

    private record Cached(FileTime modified, BufferedImage picture) {
    }

    /**
     * @param folder where the pictures go, the same as the saved games; not null
     * @param world  draws the world as it is now, at the game size; called on the game thread. Not null
     * @throws NullPointerException if an argument is null
     */
    public ThumbnailFiles(Path folder, Supplier<BufferedImage> world) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.world = Objects.requireNonNull(world, "world");
    }

    /** @throws IllegalArgumentException if the slot is less than 1 */
    @Override
    public void capture(int slot) {
        Path file = fileOf(slot);
        BufferedImage frame = world.get();
        CompletableFuture.runAsync(() -> write(shrink(frame), file), writer)
                .exceptionally(error -> {
                    LOG.log(Level.WARNING, "Could not keep the picture of " + file, error);
                    return null;
                });
    }

    /**
     * Waits until the pictures asked for so far are written (for the tests
     * and for closing the game cleanly).
     */
    public void awaitWrites() {
        CompletableFuture.runAsync(() -> { }, writer).join();
    }

    /**
     * @return the picture of the slot, or empty if it has none or it cannot be read
     * @throws IllegalArgumentException if the slot is less than 1
     */
    public Optional<BufferedImage> picture(int slot) {
        Path file = fileOf(slot);
        try {
            FileTime modified = Files.getLastModifiedTime(file);
            Cached cached = cache.get(slot);
            if (cached == null || !cached.modified().equals(modified)) {
                cached = new Cached(modified, ImageIO.read(file.toFile()));
                cache.put(slot, cached);
            }
            return Optional.ofNullable(cached.picture());
        } catch (IOException e) {
            cache.remove(slot);
            return Optional.empty();
        }
    }

    // Smooth shrinking: each small pixel is the average of the big ones it covers
    private static BufferedImage shrink(BufferedImage frame) {
        BufferedImage small = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = small.createGraphics();
        g2.drawImage(frame.getScaledInstance(WIDTH, HEIGHT, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        g2.dispose();
        return small;
    }

    // Through a temporary file, so the list never reads a half-written picture
    private void write(BufferedImage picture, Path file) {
        Path temporary = file.resolveSibling(file.getFileName() + TEMPORARY_EXTENSION);
        try {
            Files.createDirectories(folder);
            if (!ImageIO.write(picture, FORMAT, temporary.toFile())) {
                throw new IOException("No PNG writer");
            }
            replace(temporary, file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void replace(Path temporary, Path file) throws IOException {
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path fileOf(int slot) {
        if (slot < 1) {
            throw new IllegalArgumentException("slot must be >= 1 but was " + slot);
        }
        return folder.resolve(FILE_PREFIX + slot + FILE_EXTENSION);
    }
}
