package infrastructure.drivenadapters.render;

import java.awt.image.BufferedImage;

import javax.imageio.ImageIO;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import infrastructure.drivenadapters.resource.ClasspathResource;

/**
 * Reads the PNG images packaged with the game and scales them. The one place
 * where images are loaded: sprites and tiles both go through it.
 */
public class ImageLoader {

    private static final String IMAGE_EXTENSION = ".png";
    private static final ClasspathResource.Errors ERRORS = new ClasspathResource.Errors(
            TechnicalErrorMessage.IMAGE_NOT_FOUND, TechnicalErrorMessage.IMAGE_NOT_READABLE);

    static {
        // Without this Java copies each picture to a temporary file before reading it: five times slower, and a jolt
        // whenever something is seen for the first time
        ImageIO.setUseCache(false);
    }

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
        BufferedImage original = ClasspathResource.read(path, ERRORS, ImageIO::read);
        // ImageIO.read answers null, not an exception, when the bytes are not an image
        if (original == null) {
            throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_READABLE, path);
        }
        return scaler.scale(original, width, height);
    }
}
