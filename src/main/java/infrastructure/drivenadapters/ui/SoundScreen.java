package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.view.gateway.ScreenView;
import domain.model.game.Volume;
import domain.model.menu.MenuArea;
import domain.model.text.GameText;
import domain.usecase.input.SoundInputUseCase;

/**
 * Sound page: a volume bar for the music and one for the sound effects.
 * Drawn over the world during the game; over the title, on the black the
 * UiRenderer paints.
 */
public class SoundScreen implements Screen {

    private static final int CURSOR_OFFSET = 25;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    private static final float FONT_SIZE = 32f;
    // Height of the volume bars: their top is this far above the text baseline
    private static final int BAR_HEIGHT = 24;
    // Window position and size, in tiles (the same as the options window)
    private static final int FRAME_COL = 5;
    private static final int FRAME_WIDTH = 10;
    private static final int FRAME_HEIGHT = 10;
    // Rows inside the window, in tiles from its top
    private static final int FIRST_OPTION_ROW = 3;
    private static final int BACK_ROW = 9;
    // Column of the bars, in tiles from the left of the window
    private static final int BAR_COL = 4;

    private final ScreenView game;

    public SoundScreen(ScreenView game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT_SIZE));

        Point frame = new Point(tile * FRAME_COL, tile);
        UiDraw.subWindow(g2, new Rectangle(frame.x, frame.y, tile * FRAME_WIDTH, tile * FRAME_HEIGHT));
        g2.drawString(GameText.SOUND.text(), UiDraw.centeredX(g2, GameText.SOUND.text(), game.dimensions()
                .screenWidth()),
                frame.y + tile);

        int y = frame.y + tile * FIRST_OPTION_ROW;
        drawVolumeRow(g2, new Point(frame.x, y), SoundInputUseCase.MUSIC_ROW, GameText.MUSIC.text());
        drawVolumeRow(g2, new Point(frame.x, y + tile), SoundInputUseCase.SOUND_EFFECT_ROW, GameText.SOUND_EFFECTS
                .text());
        option(g2, GameText.BACK.text(), new Point(frame.x + tile, frame.y + tile * BACK_ROW),
                SoundInputUseCase.BACK_ROW);
    }

    // Name on the left, bar on the right resting on the same baseline; the bar works with the mouse
    private void drawVolumeRow(Graphics2D g2, Point rowStart, int row, String name) {
        int tile = game.dimensions().tileSize();
        option(g2, name, new Point(rowStart.x + tile, rowStart.y), row);

        Point bar = new Point(rowStart.x + tile * BAR_COL, rowStart.y - BAR_HEIGHT);
        VolumeBar.draw(g2, bar, volumeOf(row));
        game.ui().addMenuArea(MenuArea.slider(row, VolumeBar.area(bar)));
    }

    private Volume volumeOf(int row) {
        return row == SoundInputUseCase.MUSIC_ROW ? game.settings().musicVolume() : game.settings().soundEffectVolume();
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
