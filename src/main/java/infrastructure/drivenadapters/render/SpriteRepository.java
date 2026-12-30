package infrastructure.drivenadapters.render;

import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import domain.model.exceptions.TechnicalException;
import domain.model.game.Sprite;

/**
 * Turns the sprite names the entities use into images, scaled to the tile
 * size. Each image is read once and kept. It may be used from several threads.
 */
public class SpriteRepository {

    private static final String IMAGE_FOLDER = "/res/";
    private static final String PRELOAD_THREAD = "sprite-preload";
    private static final System.Logger LOG = System.getLogger(SpriteRepository.class.getName());

    private final int tileSize;
    private final ImageLoader loader = new ImageLoader();
    private final Map<Sprite, BufferedImage> images = new ConcurrentHashMap<>();

    /**
     * @param tileSize pixels of one tile on screen, &gt;= 1
     * @throws IllegalArgumentException if tileSize is below 1
     */
    public SpriteRepository(int tileSize) {
        if (tileSize < 1) {
            throw new IllegalArgumentException("tileSize must be >= 1: " + tileSize);
        }
        this.tileSize = tileSize;
    }

    /**
     * @param sprite what to show; null means "nothing"
     * @return the image scaled to sprite.width x sprite.height tiles, or null if sprite is null
     * @throws TechnicalException IMAGE_NOT_FOUND or IMAGE_NOT_READABLE
     */
    public BufferedImage image(Sprite sprite) {
        if (sprite == null) {
            return null;
        }
        return images.computeIfAbsent(sprite, this::load);
    }

    /**
     * Reads images before they are needed, on a thread of its own: whoever is met for the first time in the game
     * does not stop it. One that cannot be read is left for {@link #image}, which tells why.
     *
     * @param sprites what will be shown, not null
     * @return the thread that reads them, already running
     */
    public Thread preload(Collection<Sprite> sprites) {
        List<Sprite> pending = List.copyOf(sprites);
        Thread reader = new Thread(() -> pending.forEach(this::tryToLoad), PRELOAD_THREAD);
        reader.setDaemon(true);
        reader.setPriority(Thread.MIN_PRIORITY);
        reader.start();
        return reader;
    }

    /** @return how many images are ready now */
    int imagesRead() {
        return images.size();
    }

    private void tryToLoad(Sprite sprite) {
        try {
            image(sprite);
        } catch (TechnicalException e) {
            LOG.log(System.Logger.Level.DEBUG, "Not read in advance", e);
        }
    }

    private BufferedImage load(Sprite sprite) {
        return loader.load(IMAGE_FOLDER, sprite.name(), sprite.width() * tileSize, sprite.height() * tileSize);
    }
}
