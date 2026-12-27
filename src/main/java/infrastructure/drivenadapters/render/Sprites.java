package infrastructure.drivenadapters.render;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;

/** Picks the sprite of the right animation frame of an entity and handles transparency. */
public final class Sprites {

    private Sprites() {
    }

    /** @param opacity 0 = invisible, 1 = solid */
    public static void setOpacity(Graphics2D g2, float opacity) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
    }
}
