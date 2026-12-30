package infrastructure.drivenadapters.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

import domain.model.text.GameText;
import domain.usecase.input.GameOverInputUseCase;
import domain.usecase.view.gateway.ScreenView;

/**
 * The player has died: the world stops and loses its colour, its edges fill
 * with blood, a black band opens across it and the words fall on it, big and
 * red, and drip. A moment later it offers Retry / Quit.
 */
public class GameOverScreen implements Screen {

    // When each thing happens, in frames since the death
    private static final int GREY_FRAMES = 45;
    private static final int BAND_AT = 40;
    private static final int BAND_FRAMES = 10;
    private static final int WORDS_AT = 50;
    private static final int WORDS_FRAMES = 14;
    private static final int DRIPS_AT = WORDS_AT + WORDS_FRAMES;
    private static final int OPTIONS_FRAMES = 25;

    private static final Color BLOOD = new Color(176, 12, 12);
    private static final Color DARK_BLOOD = new Color(96, 0, 0);
    private static final Color CLEAR = new Color(40, 0, 0, 0);
    private static final Color EDGE = new Color(40, 0, 0, 235);
    private static final Color BAND = new Color(0, 0, 0, 205);
    private static final MenuCursor CURSOR = new MenuCursor(40);

    private static final float TITLE_FONT_SIZE = 120f;
    private static final float OPTION_FONT_SIZE = 44f;
    private static final int BAND_HEIGHT = 150;
    private static final int BAND_LINE = 3;
    private static final int SHADOW_OFFSET = 5;
    // The words start this many times bigger, and fall into their place
    private static final double FALLS_FROM = 2.6;
    // Where the band is, in parts of the height of the screen
    private static final double BAND_MIDDLE = 0.42;
    private static final int OPTION_SPACING = 52;
    private static final int OPTIONS_BELOW_BAND = 75;
    // Drops: where along the words (in hundredths), how far they get and how wide they are
    private static final int[][] DRIPS = { { 7, 34, 4 }, { 19, 58, 5 }, { 33, 26, 3 }, { 48, 70, 5 }, { 61, 40, 4 },
            { 74, 54, 4 }, { 88, 30, 5 } };
    private static final double DRIP_SPEED = 0.45;

    private final ScreenView game;

    public GameOverScreen(ScreenView game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int frame = game.ui().framesOnThisScreen();
        Composite before = g2.getComposite();
        loseColour(g2, part(frame, 0, GREY_FRAMES));
        g2.setComposite(before);
        drawBand(g2, part(frame, BAND_AT, BAND_FRAMES));
        drawWords(g2, frame);
        drawOptions(g2, part(frame, GameOverInputUseCase.OPTIONS_AFTER_FRAMES, OPTIONS_FRAMES));
        g2.setComposite(before);
    }

    // How much of something that lasts a while has gone by: 0 to 1
    private static float part(int frame, int start, int length) {
        return Math.clamp((frame - start) / (float) length, 0f, 1f);
    }

    private void loseColour(Graphics2D g2, float amount) {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        g2.setComposite(new GreyComposite(amount));
        g2.fillRect(0, 0, width, height);
        g2.setComposite(AlphaComposite.SrcOver.derive(amount));
        g2.setPaint(new RadialGradientPaint(width / 2f, height / 2f, (float) Math.hypot(width, height) / 2,
                new float[] { 0.25f, 1f }, new Color[] { CLEAR, EDGE }));
        g2.fillRect(0, 0, width, height);
    }

    private int middle() {
        return (int) (game.dimensions().screenHeight() * BAND_MIDDLE);
    }

    private void drawBand(Graphics2D g2, float open) {
        int height = Math.round(BAND_HEIGHT * open);
        if (height == 0) {
            return;
        }
        int width = game.dimensions().screenWidth();
        int top = middle() - height / 2;
        g2.setColor(BAND);
        g2.fillRect(0, top, width, height);
        g2.setColor(DARK_BLOOD);
        g2.fillRect(0, top, width, BAND_LINE);
        g2.fillRect(0, top + height - BAND_LINE, width, BAND_LINE);
    }

    private void drawWords(Graphics2D g2, int frame) {
        float fallen = part(frame, WORDS_AT, WORDS_FRAMES);
        if (fallen <= 0) {
            return;
        }
        Object smooth = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape words = words(g2, FALLS_FROM + (1 - FALLS_FROM) * fallen * fallen);
        g2.setComposite(AlphaComposite.SrcOver.derive(fallen));
        g2.translate(SHADOW_OFFSET, SHADOW_OFFSET);
        g2.setColor(Color.black);
        g2.fill(words);
        g2.translate(-SHADOW_OFFSET, -SHADOW_OFFSET);
        g2.setColor(BLOOD);
        g2.fill(words);
        drip(g2, words.getBounds2D(), frame - DRIPS_AT);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smooth == null
                ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : smooth);
    }

    // Their outline, so many times their size, with its middle in the middle of the band
    private Shape words(Graphics2D g2, double size) {
        Font font = g2.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE);
        GlyphVector letters = font.createGlyphVector(g2.getFontRenderContext(), GameText.GAME_OVER.text());
        Rectangle2D box = letters.getVisualBounds();
        AffineTransform place = AffineTransform.getTranslateInstance(game.dimensions().screenWidth() / 2.0, middle());
        place.scale(size, size);
        place.translate(-box.getCenterX(), -box.getCenterY());
        return place.createTransformedShape(letters.getOutline());
    }

    private static void drip(Graphics2D g2, Rectangle2D words, int frames) {
        for (int[] drip : DRIPS) {
            int length = (int) Math.min(drip[1], frames * DRIP_SPEED * drip[1] / DRIPS[0][1]);
            if (length > 0) {
                int x = (int) (words.getX() + words.getWidth() * drip[0] / 100);
                int y = (int) words.getMaxY() - drip[2];
                g2.fillRoundRect(x, y, drip[2], length + drip[2], drip[2], drip[2]);
                g2.fillOval(x - 1, y + length, drip[2] + 2, drip[2] + 3);
            }
        }
    }

    private void drawOptions(Graphics2D g2, float seen) {
        if (seen <= 0) {
            return;
        }
        g2.setComposite(AlphaComposite.SrcOver.derive(seen));
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, OPTION_FONT_SIZE));
        int y = middle() + BAND_HEIGHT / 2 + OPTIONS_BELOW_BAND;
        drawCenteredOption(g2, GameText.RETRY.text(), y, GameOverInputUseCase.RETRY);
        drawCenteredOption(g2, GameText.QUIT.text(), y + OPTION_SPACING, GameOverInputUseCase.QUIT);
    }

    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        int x = UiDraw.centeredX(g2, text, game.dimensions().screenWidth());
        CURSOR.option(g2, text, new Point(x, y), game.ui().selectedOption == optionIndex);
    }
}
