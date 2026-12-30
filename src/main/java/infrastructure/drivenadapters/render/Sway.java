package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

import domain.model.game.GameMap;
import domain.usecase.view.gateway.WorldView;

/**
 * What grows on the ground bends with the wind: the foot stays where it is and
 * the top moves the most. Each picture is bent once for each pixel its top can
 * move, and those are used again and again.
 */
public class Sway {

    // The top moves up to this part of the height of the picture
    private static final int MOST_PART = 4;

    private final WorldView game;
    private final Map<BufferedImage, BufferedImage[]> bent = new WeakHashMap<>();

    /** @throws NullPointerException if game is null */
    public Sway(WorldView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * @param height of a picture, in pixels
     * @return how much wider than it, on each side, its bent pictures are
     */
    public static int margin(int height) {
        return height / MOST_PART;
    }

    /**
     * How far the top of something growing there moves now. Only outdoors.
     *
     * @param col    column of the tile
     * @param row    row of the tile
     * @param height of its picture, in pixels
     * @return pixels to the right, from -margin to margin
     */
    public int shiftAt(int col, int row, int height) {
        if (game.world().currentMap() != GameMap.WORLD.ordinal()) {
            return 0;
        }
        return Math.round(game.weather().wind(game.clock().time()).leanAt(col, row) * margin(height));
    }

    /**
     * @param picture how it looks without wind, not null
     * @param shift   see {@link #shiftAt}
     * @return the same bent; the original begins {@link #margin} pixels from its left
     */
    public BufferedImage bend(BufferedImage picture, int shift) {
        int margin = margin(picture.getHeight());
        BufferedImage[] ready = bent.computeIfAbsent(picture, any -> new BufferedImage[margin * 2 + 1]);
        int index = Math.clamp((long) shift + margin, 0, ready.length - 1);
        if (ready[index] == null) {
            ready[index] = paint(picture, index - margin, margin);
        }
        return ready[index];
    }

    // Row by row: with the square of its height, so that it bends instead of falling to one side
    private static BufferedImage paint(BufferedImage picture, int shift, int margin) {
        int width = picture.getWidth();
        int height = picture.getHeight();
        BufferedImage image = new BufferedImage(width + margin * 2, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        for (int y = 0; y < height; y++) {
            float up = (float) (height - y) / height;
            int x = margin + Math.round(shift * up * up);
            g2.drawImage(picture, x, y, x + width, y + 1, 0, y, width, y + 1, null);
        }
        g2.dispose();
        return image;
    }
}
