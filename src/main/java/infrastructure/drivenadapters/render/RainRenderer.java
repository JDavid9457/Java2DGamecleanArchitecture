package infrastructure.drivenadapters.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.Random;

import domain.model.game.GameMap;
import domain.usecase.view.WorldView;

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
    private static final int SPLASH_FRAMES = 8;
    private static final int SPLASH_WIDTH = 8;
    private static final int SPLASH_HEIGHT = 3;
    private static final int MOST_VEIL_ALPHA = 70;
    private static final int VEIL_STEPS = 14;
    private static final Color VEIL = new Color(40, 50, 70);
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
    private BufferedImage veil;
    private int veilStep = -1;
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

    /** Draws this frame's rain over whatever was drawn before. */
    public void draw(Graphics2D g2) {
        frame++;
        float intensity = game.weather().intensity();
        if (intensity == 0f || game.world().currentMap() != GameMap.WORLD.ordinal()) {
            return;
        }
        drawVeil(g2, intensity);
        drawDrops(g2, Math.round(MOST_DROPS * intensity));
        drawSplashes(g2, Math.round(MOST_SPLASHES * intensity));
    }

    private void drawVeil(Graphics2D g2, float intensity) {
        int step = Math.round(intensity * VEIL_STEPS);
        if (step == 0) {
            return;
        }
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        if (veil == null || veilStep != step) {
            veil = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            int alpha = Math.round(MOST_VEIL_ALPHA * (step / (float) VEIL_STEPS));
            Graphics2D canvas = veil.createGraphics();
            canvas.setComposite(AlphaComposite.Src);
            canvas.setColor(new Color(VEIL.getRed(), VEIL.getGreen(), VEIL.getBlue(), alpha));
            canvas.fillRect(0, 0, width, height);
            canvas.dispose();
            veilStep = step;
        }
        g2.drawImage(veil, 0, 0, null);
    }

    // Crisp pixel-art slanted drops using fillRect (much faster than BasicStroke(2f) diagonal lines)
    private void drawDrops(Graphics2D g2, int count) {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        int partHeight = DROP_LENGTH / 3;
        g2.setColor(DROP);
        for (int i = 0; i < count; i++) {
            int x = Math.floorMod(dropX[i] - frame * DRIFT, width);
            int y = Math.floorMod(dropY[i] + frame * FALL_SPEED, height);
            g2.fillRect(x, y, 2, partHeight);
            g2.fillRect(x - 1, y + partHeight, 2, partHeight);
            g2.fillRect(x - 2, y + partHeight * 2, 2, partHeight);
        }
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
