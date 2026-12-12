package infrastructure.drivenadapters.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;

/**
 * Reads the PNG images packaged with the game and scales them. The one place
 * where images are loaded: sprites and tiles both go through it.
 */
public class ImageLoader {

    private static final String IMAGE_EXTENSION = ".png";

    private final ImageScaler scaler = new ImageScaler();

    /**
     * @param folder classpath folder ending in '/', for example "/res/tiles/"; not null
     * @param name   image name without extension, for example "grass00"; not null
     * @param width  width of the result in pixels, &gt;= 1
     * @param height height of the result in pixels, &gt;= 1
     * @return a new image of width x height pixels
     * @throws TechnicalException IMAGE_NOT_FOUND if the file is missing,
     *                            IMAGE_NOT_READABLE if it is not a readable image
     */
    public BufferedImage load(String folder, String name, int width, int height) {
        String path = folder + name + IMAGE_EXTENSION;
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            if (stream == null) {
                throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_FOUND, path);
            }
            return scaler.scale(read(stream, path), width, height);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_READABLE, path, e);
        }
    }

    // ImageIO.read answers null, not an exception, when the bytes are not an image
    private static BufferedImage read(InputStream stream, String path) throws IOException {
        BufferedImage image = ImageIO.read(stream);
        if (image == null) {
            throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_READABLE, path);
        }
        return image;
    }
}
