package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

import domain.model.game.Volume;
import org.junit.jupiter.api.Test;

class VolumeBarTest {

    @Test
    void mutedShowsOff() {
        assertEquals("Off", VolumeBar.label(new Volume(0)));
    }

    @Test
    void otherVolumesShowThePercent() {
        assertEquals("10%", VolumeBar.label(new Volume(1)));
        assertEquals("60%", VolumeBar.label(new Volume(6)));
        assertEquals("100%", VolumeBar.label(new Volume(Volume.MAX)));
    }

    @Test
    void theBarHasOneSegmentPerStep() {
        assertEquals(Volume.MAX * 14 + (Volume.MAX - 1) * 3, VolumeBar.barWidth());
    }

    @Test
    void contractRejectsNulls() {
        Graphics2D g2 = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
        Point at = new Point();
        assertThrows(NullPointerException.class, () -> VolumeBar.draw(g2, null, Volume.DEFAULT));
        assertThrows(NullPointerException.class, () -> VolumeBar.draw(g2, at, null));
        g2.dispose();
    }
}
