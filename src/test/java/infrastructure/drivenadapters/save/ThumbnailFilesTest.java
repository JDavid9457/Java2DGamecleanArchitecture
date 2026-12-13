package infrastructure.drivenadapters.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ThumbnailFilesTest {

    @TempDir
    Path folder;

    // A green world, like the grass
    private static BufferedImage greenWorld() {
        BufferedImage world = new BufferedImage(960, 576, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = world.createGraphics();
        g2.setColor(new Color(0, 160, 0));
        g2.fillRect(0, 0, 960, 576);
        g2.dispose();
        return world;
    }

    @Test
    void theWorldIsKeptSmallNextToTheSave() {
        ThumbnailFiles thumbnails = new ThumbnailFiles(folder.resolve("saves"), ThumbnailFilesTest::greenWorld);

        thumbnails.capture(2);
        thumbnails.awaitWrites();

        BufferedImage picture = thumbnails.picture(2).orElseThrow();
        assertEquals(ThumbnailFiles.WIDTH, picture.getWidth());
        assertEquals(ThumbnailFiles.HEIGHT, picture.getHeight());
        assertEquals(new Color(0, 160, 0).getRGB(), picture.getRGB(80, 48));
        assertFalse(Files.exists(folder.resolve("saves/slot2.png.tmp")));
    }

    @Test
    void aSlotWithoutPictureHasNone() {
        ThumbnailFiles thumbnails = new ThumbnailFiles(folder, ThumbnailFilesTest::greenWorld);

        assertEquals(Optional.empty(), thumbnails.picture(1));
    }

    @Test
    void aBrokenPictureIsTreatedAsNone() throws IOException {
        Files.writeString(folder.resolve("slot1.png"), "not a picture");
        ThumbnailFiles thumbnails = new ThumbnailFiles(folder, ThumbnailFilesTest::greenWorld);

        assertTrue(thumbnails.picture(1).isEmpty());
    }

    // Writing fails (the folder is a file): only logged, the game is not stopped
    @Test
    void aPictureThatCannotBeWrittenDoesNotStopTheGame() throws IOException {
        Path notAFolder = Files.createFile(folder.resolve("saves"));
        ThumbnailFiles thumbnails = new ThumbnailFiles(notAFolder, ThumbnailFilesTest::greenWorld);

        thumbnails.capture(1);
        thumbnails.awaitWrites();

        assertTrue(thumbnails.picture(1).isEmpty());
    }
}
