package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import org.junit.jupiter.api.Test;

class ImageLoaderTest {

    private final ImageLoader loader = new ImageLoader();

    @Test
    void loadsAnImageScaledToTheAskedSize() {
        BufferedImage image = loader.load("/res/tiles/", "grass00", 30, 20);

        assertEquals(30, image.getWidth());
        assertEquals(20, image.getHeight());
    }

    @Test
    void aMissingImageFailsWithItsPath() {
        TechnicalException error = assertThrows(TechnicalException.class,
                () -> loader.load("/res/tiles/", "does_not_exist", 48, 48));

        assertEquals(TechnicalErrorMessage.IMAGE_NOT_FOUND, error.error());
        assertEquals("[T001] Image not found: /res/tiles/does_not_exist.png", error.getMessage());
    }

    @Test
    void aFileThatIsNotAnImageIsNotReadable() {
        TechnicalException error = assertThrows(TechnicalException.class,
                () -> loader.load("/res/test/", "not_an_image", 48, 48));

        assertEquals(TechnicalErrorMessage.IMAGE_NOT_READABLE, error.error());
    }
}
