package infrastructure.drivenadapters.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.Objects;

import domain.model.character.Gauge;
import domain.usecase.view.gateway.ScreenView;

/**
 * Red at the edges of the screen when the player is badly hurt, beating like
 * a heart: the less life, the redder and the faster. Each hit also flashes
 * the edges red for a moment.
 */
public class DamageVignette {

    // It starts at half life and is strongest at the last point
    private static final float STARTS_AT = 0.5f;
    private static final int MOST_ALPHA = 190;
    private static final int FLASH_ALPHA = 150;
    private static final int FLASH_FRAMES = 20;
    // The beat: slow when just hurt, fast near death (radians per frame)
    private static final double SLOW_BEAT = 0.06;
    private static final double FAST_BEAT = 0.22;
    private static final float BEAT_DEPTH = 0.3f;
    // The middle of the screen stays clear
    private static final float CLEAR_PART = 0.45f;
    private static final Color CLEAR = new Color(200, 0, 0, 0);
    private static final Color RED = new Color(200, 0, 0);

    private final ScreenView game;
    private int lastLife = -1;
    private int flashLeft;
    private long frame;
    private BufferedImage edges;

    /** @throws NullPointerException if game is null */
    public DamageVignette(ScreenView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * How badly hurt: 0 from half life up, growing to 1 at the last point of life.
     *
     * @param life the player's life now and its maximum
     * @return 0 to 1
     */
    static float danger(Gauge life) {
        float left = (float) life.current() / life.max();
        if (left >= STARTS_AT || life.max() <= 1) {
            return 0f;
        }
        float lastPoint = 1f / life.max();
        return Math.min(1f, (STARTS_AT - left) / (STARTS_AT - lastPoint));
    }

    /** Draws this frame's red over whatever was drawn before. */
    public void draw(Graphics2D g2) {
        frame++;
        Gauge life = game.player().life();
        noticeHit(life.current());
        float danger = danger(life);
        double beat = SLOW_BEAT + (FAST_BEAT - SLOW_BEAT) * danger;
        float pulse = 1f - BEAT_DEPTH * (float) (0.5 + 0.5 * Math.sin(frame * beat));
        int alpha = Math.round(MOST_ALPHA * danger * pulse);
        alpha = Math.max(alpha, FLASH_ALPHA * flashLeft / FLASH_FRAMES);
        if (alpha > 0) {
            paintEdges(g2, Math.min(255, alpha));
        }
    }

    // Losing life since the last frame starts a flash
    private void noticeHit(int life) {
        if (lastLife >= 0 && life < lastLife) {
            flashLeft = FLASH_FRAMES;
        } else if (flashLeft > 0) {
            flashLeft--;
        }
        lastLife = life;
    }

    // Painted once as red as it can be; each beat only changes how much of it is seen
    private void paintEdges(Graphics2D g2, int alpha) {
        if (edges == null) {
            edges = redEdges();
        }
        Composite before = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha / 255f));
        g2.drawImage(edges, 0, 0, null);
        g2.setComposite(before);
    }

    private BufferedImage redEdges() {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setPaint(new RadialGradientPaint(width / 2f, height / 2f, (float) Math.hypot(width, height) / 2,
                new float[] { 0f, CLEAR_PART, 1f }, new Color[] { CLEAR, CLEAR, RED }));
        g2.fillRect(0, 0, width, height);
        g2.dispose();
        return image;
    }
}
