package infrastructure.drivenadapters.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.Sprite;

/**
 * Turns the sprite names the entities use into images, scaled to the tile
 * size. Each image is read once and kept.
 */
public class SpriteRepository {

    private static final String IMAGE_FOLDER = "/res/";
    private static final String IMAGE_EXTENSION = ".png";

    private final int tileSize;
    private final ImageScaler scaler = new ImageScaler();
    private final Map<Sprite, BufferedImage> images = new HashMap<>();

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

    private BufferedImage load(Sprite sprite) {
        String path = IMAGE_FOLDER + sprite.name() + IMAGE_EXTENSION;
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            if (stream == null) {
                throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_FOUND, path);
            }
            return scaler.scale(ImageIO.read(stream), sprite.width() * tileSize, sprite.height() * tileSize);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_READABLE, path, e);
        }
    }
}
