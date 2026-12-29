package infrastructure.drivenadapters.ui.cutscene;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Objects;

import domain.model.game.Sprite;
import infrastructure.drivenadapters.render.SpriteRepository;

/** Where the shots are drawn: puts pictures at places given in tiles, turned or faded, with smoke and explosions. */
final class Stage {

    /** Size of the screen, in tiles. */
    static final int WIDTH = 20;
    static final int HEIGHT = 12;

    private static final int EXPLOSION_PICTURES = 4;
    private static final Sprite PUFF = Sprite.tile("cutscene/puff");

    private final SpriteRepository sprites;
    private final int tile;

    Stage(SpriteRepository sprites, int tile) {
        this.sprites = Objects.requireNonNull(sprites, "sprites");
        this.tile = tile;
    }

    /** The picture with its top left corner there. */
    void put(Graphics2D g2, Sprite picture, double col, double row) {
        g2.drawImage(sprites.image(picture), pixels(col), pixels(row), null);
    }

    /** The picture centred there and turned, in radians clockwise. */
    void putTurned(Graphics2D g2, Sprite picture, Spot centre, double angle) {
        BufferedImage image = sprites.image(picture);
        AffineTransform before = g2.getTransform();
        g2.translate(pixels(centre.col()), pixels(centre.row()));
        g2.rotate(angle);
        g2.drawImage(image, -image.getWidth() / 2, -image.getHeight() / 2, null);
        g2.setTransform(before);
    }

    /** A strip wider than the screen that goes by to the left without end. */
    void scroll(Graphics2D g2, Sprite strip, double colsGone, double row) {
        double start = -(colsGone % strip.width());
        put(g2, strip, start, row);
        put(g2, strip, start + strip.width(), row);
    }

    /** Smoke that something left behind on its way there: older puffs are bigger and fainter. */
    void smoke(Graphics2D g2, Spot at, Spot back) {
        int puffs = 12;
        Composite before = g2.getComposite();
        for (int i = puffs; i > 0; i--) {
            double age = (double) i / puffs;
            int size = (int) (tile * (0.5 + age * 1.6));
            double sway = Math.sin(i * 2.4) * 0.2;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.95 - age * 0.75)));
            g2.drawImage(sprites.image(PUFF), pixels(at.col() + back.col() * age + sway) - size / 2,
                    pixels(at.row() + back.row() * age + sway) - size / 2, size, size, null);
        }
        g2.setComposite(before);
    }

    /**
     * An explosion centred there.
     *
     * @param tiles its size
     * @param done  how far it has gone: nothing is drawn at 0 nor at 1
     */
    void explosion(Graphics2D g2, Spot centre, double tiles, double done) {
        if (done <= 0 || done >= 1) {
            return;
        }
        int picture = 1 + (int) (done * EXPLOSION_PICTURES);
        int size = pixels(tiles);
        g2.drawImage(sprites.image(new Sprite("effect/explosion_" + picture, 3, 3)), pixels(centre.col()) - size / 2,
                pixels(centre.row()) - size / 2, size, size, null);
    }

    /** The whole screen in that colour. */
    void veil(Graphics2D g2, Color color, double opacity) {
        int alpha = (int) (255 * Math.clamp(opacity, 0, 1));
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        g2.fillRect(0, 0, pixels(WIDTH), pixels(HEIGHT));
    }

    /** The camera shakes: call it before drawing, and undo it with the transform that was there. */
    void shake(Graphics2D g2, int frame, double strength) {
        g2.translate(Math.sin(frame * 1.7) * strength * tile, Math.cos(frame * 2.3) * strength * tile);
    }

    private int pixels(double tiles) {
        return (int) Math.round(tiles * tile);
    }

    /** @return how far {@code t} has gone from {@code from} to {@code to}, within 0..1 */
    static double part(double t, double from, double to) {
        return Math.clamp((t - from) / (to - from), 0, 1);
    }

    /** @return a value between both, {@code t} of the way */
    static double between(double from, double to, double t) {
        return from + (to - from) * t;
    }
}
