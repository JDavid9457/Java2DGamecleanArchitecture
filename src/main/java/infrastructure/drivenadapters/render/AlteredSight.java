package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.function.Consumer;

import domain.model.character.Intoxication;
import domain.model.game.Sprite;
import domain.usecase.view.gateway.WorldView;

/**
 * The world as the player sees it when they are not themselves: it sways and
 * doubles when they are drunk; with the mushrooms it melts in colours, with
 * faces that are not there. Sober, the world is drawn as it is, at no cost.
 */
class AlteredSight {

    // The world is cut into strips this high, and each one moves on its own
    private static final int STRIP = 4;
    private static final double DRUNK_SWAY = 16;
    private static final double VISIONS_SWAY = 22;
    private static final double WAVE_LENGTH = 0.022;
    private static final double WAVE_SPEED = 0.045;
    private static final double DOUBLE_VISION = 26;
    private static final float DOUBLE_OPACITY = 0.45f;
    private static final int COLOUR_ALPHA = 120;
    private static final int COLOURS = 6;
    // The colours are painted this many times smaller and then enlarged: much faster, and blurred anyway
    private static final int HAZE_SCALE = 8;
    private static final float HUE_SPEED = 0.004f;
    private static final Sprite[] PHANTOMS = { Sprite.tile("monster/zombie_down_1"),
            Sprite.tile("monster/greenslime_down_1"), Sprite.tile("monster/robot_down_1") };
    private static final int PHANTOM_COUNT = 5;
    private static final float PHANTOM_OPACITY = 0.55f;

    private final WorldView game;
    private final SpriteRepository sprites;
    private BufferedImage picture;
    private long frame;

    AlteredSight(WorldView game, SpriteRepository sprites) {
        this.game = Objects.requireNonNull(game, "game");
        this.sprites = Objects.requireNonNull(sprites, "sprites");
    }

    /**
     * @param g2    where to draw, not null
     * @param world draws the world as it is, not null
     */
    void draw(Graphics2D g2, Consumer<Graphics2D> world) {
        Intoxication state = game.player().intoxication();
        double drunk = state.drunkenness();
        double visions = state.visions();
        if (drunk <= 0 && visions <= 0) {
            world.accept(g2);
            return;
        }
        frame++;
        takePicture(g2, world);
        drawSwaying(g2, DRUNK_SWAY * drunk + VISIONS_SWAY * visions);
        if (drunk > 0) {
            drawDouble(g2, drunk);
        }
        if (visions > 0) {
            drawPhantoms(g2, visions);
            drawColours(g2, visions);
        }
    }

    private void takePicture(Graphics2D g2, Consumer<Graphics2D> world) {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        if (picture == null) {
            picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D canvas = picture.createGraphics();
        canvas.setColor(Color.black);
        canvas.fillRect(0, 0, width, height);
        canvas.setFont(g2.getFont());
        world.accept(canvas);
        canvas.dispose();
    }

    private void drawSwaying(Graphics2D g2, double sway) {
        int width = picture.getWidth();
        int height = picture.getHeight();
        // The strips leave gaps at both sides: the picture as it is shows through
        int gap = (int) Math.ceil(sway);
        g2.drawImage(picture, 0, 0, gap, height, 0, 0, gap, height, null);
        g2.drawImage(picture, width - gap, 0, width, height, width - gap, 0, width, height, null);
        for (int y = 0; y < height; y += STRIP) {
            int shift = (int) Math.round(sway * Math.sin(y * WAVE_LENGTH + frame * WAVE_SPEED));
            g2.drawImage(picture, shift, y, shift + width, y + STRIP, 0, y, width, y + STRIP, null);
        }
    }

    // The same picture again, see-through, that comes and goes to one side
    private void drawDouble(Graphics2D g2, double drunk) {
        int shift = (int) Math.round(DOUBLE_VISION * drunk * Math.sin(frame * WAVE_SPEED / 2));
        Sprites.setOpacity(g2, (float) (DOUBLE_OPACITY * Math.min(1, 2 * drunk)));
        g2.drawImage(picture, shift, shift / 3, null);
        Sprites.setOpacity(g2, 1f);
    }

    // Monsters that are not there turn round the player, and grow and shrink as they breathe
    private void drawPhantoms(Graphics2D g2, double visions) {
        int tile = game.dimensions().tileSize();
        for (int i = 0; i < PHANTOM_COUNT; i++) {
            double angle = frame * 0.008 * (i % 2 == 0 ? 1 : -1) + i * 2 * Math.PI / PHANTOM_COUNT;
            double far = tile * (3.6 + Math.sin(frame * 0.02 + i));
            int size = (int) (tile * (1.8 + 0.7 * Math.sin(frame * 0.03 + i * 2)));
            int x = (int) (game.dimensions().screenWidth() / 2 + Math.cos(angle) * far * 1.6 - size / 2.0);
            int y = (int) (game.dimensions().screenHeight() / 2 + Math.sin(angle) * far - size / 2.0);
            double breath = 0.5 + 0.5 * Math.sin(frame * 0.025 + i * 1.7);
            Sprites.setOpacity(g2, (float) (PHANTOM_OPACITY * visions * breath));
            g2.drawImage(sprites.image(PHANTOMS[i % PHANTOMS.length]), x, y, size, size, null);
        }
        Sprites.setOpacity(g2, 1f);
    }

    // Rings of every colour that come out of the player
    private void drawColours(Graphics2D g2, double visions) {
        int width = game.dimensions().screenWidth() / HAZE_SCALE;
        int height = game.dimensions().screenHeight() / HAZE_SCALE;
        float[] places = new float[COLOURS];
        Color[] colours = new Color[COLOURS];
        for (int i = 0; i < COLOURS; i++) {
            places[i] = i / (float) (COLOURS - 1);
            int rgb = Color.HSBtoRGB(places[i] - frame * HUE_SPEED, 0.9f, 1f) & 0xFFFFFF;
            int alpha = (int) (COLOUR_ALPHA * visions * (0.35 + 0.65 * places[i]));
            colours[i] = new Color(rgb | alpha << 24, true);
        }
        BufferedImage haze = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = haze.createGraphics();
        canvas.setPaint(new RadialGradientPaint(width / 2f, height / 2f, (float) Math.hypot(width, height) / 2,
                places, colours));
        canvas.fillRect(0, 0, width, height);
        canvas.dispose();
        g2.drawImage(haze, 0, 0, width * HAZE_SCALE, height * HAZE_SCALE, null);
    }
}
