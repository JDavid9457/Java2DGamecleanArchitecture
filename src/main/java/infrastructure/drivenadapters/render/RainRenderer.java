package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.Random;

import domain.model.game.GameMap;
import domain.usecase.view.gateway.WorldView;

/**
 * The rain over the world map: a grey veil, drops falling slantwise and small
 * splashes on the ground. How much of it is seen follows the weather's
 * intensity, so a shower comes and goes little by little. Indoors there is
 * no rain.
 */
public class RainRenderer {

    private static final int MOST_DROPS = 220;
    private static final int MOST_SPLASHES = 40;
    // How the drops fall: pixels per frame down and sideways, and their length
    private static final int FALL_SPEED = 14;
    private static final int DRIFT = 3;
    private static final int DROP_LENGTH = 15;
    private static final int DROP_PARTS = 3;
    private static final int SPLASH_FRAMES = 8;
    private static final int SPLASH_WIDTH = 8;
    private static final int SPLASH_HEIGHT = 3;
    private static final int MOST_VEIL_ALPHA = 70;
    private static final int VEIL = 0x283246;
    private static final Color DROP = new Color(200, 220, 245, 215);
    private static final Color SPLASH = new Color(210, 225, 245, 150);
    // The same drops every time: each one only moves with the frame count
    private static final long SEED = 7;

    private final WorldView game;
    private final int[] dropX = new int[MOST_DROPS];
    private final int[] dropY = new int[MOST_DROPS];
    private final int[] splashX = new int[MOST_SPLASHES];
    private final int[] splashY = new int[MOST_SPLASHES];
    private final int[] splashDelay = new int[MOST_SPLASHES];
    private final BufferedImage drop = paintDrop();
    private int frame;

    /** @throws NullPointerException if game is null */
    public RainRenderer(WorldView game) {
        this.game = Objects.requireNonNull(game, "game");
        Random random = new Random(SEED);
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        for (int i = 0; i < MOST_DROPS; i++) {
            dropX[i] = random.nextInt(width);
            dropY[i] = random.nextInt(height);
        }
        for (int i = 0; i < MOST_SPLASHES; i++) {
            splashX[i] = random.nextInt(width);
            splashY[i] = random.nextInt(height);
            splashDelay[i] = random.nextInt(SPLASH_FRAMES * 4);
        }
    }

    /**
     * Draws this frame's rain over whatever was drawn before.
     *
     * @param g2      where to draw: that picture, not null
     * @param picture the world, as big as the screen and of TYPE_INT_RGB, not null
     */
    public void draw(Graphics2D g2, BufferedImage picture) {
        frame++;
        float intensity = game.weather().intensity();
        if (intensity == 0f || game.world().currentMap() != GameMap.WORLD.ordinal()) {
            return;
        }
        Veil.cover(picture, VEIL, Math.round(MOST_VEIL_ALPHA * intensity));
        drawDrops(g2, Math.round(MOST_DROPS * intensity));
        drawSplashes(g2, Math.round(MOST_SPLASHES * intensity));
    }

    // Each drop falls from where it started, wrapping round the screen
    private void drawDrops(Graphics2D g2, int count) {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        for (int i = 0; i < count; i++) {
            int x = Math.floorMod(dropX[i] - frame * DRIFT, width);
            int y = Math.floorMod(dropY[i] + frame * FALL_SPEED, height);
            g2.drawImage(drop, x - DROP_PARTS + 1, y, null);
        }
    }

    // Slanted, in three steps. A small picture is painted much faster than its three see-through rectangles
    private static BufferedImage paintDrop() {
        BufferedImage image = new BufferedImage(DROP_PARTS + 1, DROP_LENGTH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(DROP);
        int partHeight = DROP_LENGTH / DROP_PARTS;
        for (int part = 0; part < DROP_PARTS; part++) {
            g2.fillRect(DROP_PARTS - 1 - part, part * partHeight, 2, partHeight);
        }
        g2.dispose();
        return image;
    }

    // A splash opens on the ground for a few frames, then waits its turn again
    private void drawSplashes(Graphics2D g2, int count) {
        g2.setColor(SPLASH);
        int cycle = SPLASH_FRAMES * 4;
        for (int i = 0; i < count; i++) {
            int age = (frame + splashDelay[i]) % cycle;
            if (age < SPLASH_FRAMES) {
                int grow = age * SPLASH_WIDTH / SPLASH_FRAMES;
                g2.drawOval(splashX[i] - grow / 2, splashY[i], grow, SPLASH_HEIGHT);
            }
        }
    }
}
