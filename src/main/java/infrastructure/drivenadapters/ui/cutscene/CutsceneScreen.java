package infrastructure.drivenadapters.ui.cutscene;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import domain.model.cutscene.Shot;
import domain.model.cutscene.ShotId;
import domain.model.text.StoryText;
import domain.usecase.view.gateway.ScreenView;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.ui.Screen;
import infrastructure.drivenadapters.ui.UiDraw;

/** Plays the scenes of the story: each shot has its painter, between two black bars, with its words below. */
public class CutsceneScreen implements Screen {

    private static final float FONT_SIZE = 30f;
    private static final float KEYS_FONT_SIZE = 20f;
    private static final int LINE_HEIGHT = 34;
    private static final double TOP_BAR_TILES = 0.75;
    private static final double BOTTOM_BAR_TILES = 1.75;
    private static final int MARGIN = 12;
    // Each shot comes out of the black and goes back to it, in this many frames
    private static final int FADE_FRAMES = 14;
    private static final Color KEYS = new Color(150, 150, 160);

    private final ScreenView game;
    private final Stage stage;
    private final Map<ShotId, ShotPainter> painters = new EnumMap<>(ShotId.class);

    /**
     * @param game    what is being played, not null
     * @param sprites the pictures, not null
     */
    public CutsceneScreen(ScreenView game, SpriteRepository sprites) {
        this.game = Objects.requireNonNull(game, "game");
        stage = new Stage(sprites, game.dimensions().tileSize());
        AirShots air = new AirShots(stage);
        GroundShots ground = new GroundShots(stage);
        painters.put(ShotId.CABIN, air::cabin);
        painters.put(ShotId.WINDOW, air::window);
        painters.put(ShotId.IMPACT, air::impact);
        painters.put(ShotId.FALLING, air::falling);
        painters.put(ShotId.WITNESS, ground::witness);
        painters.put(ShotId.CRASH, ground::crash);
        painters.put(ShotId.BICYCLE, ground::bicycle);
        painters.put(ShotId.BLACK, (g2, t, frame) -> stage.veil(g2, Color.black, 1));
    }

    @Override
    public void draw(Graphics2D g2) {
        game.cutscene().shot().ifPresent(shot -> draw(g2, shot, game.cutscene().frame()));
    }

    private void draw(Graphics2D g2, Shot shot, int frame) {
        stage.veil(g2, Color.black, 1);
        painters.get(shot.id()).paint(g2, (double) frame / shot.frames(), frame);
        // An impact cuts in: it does not come slowly out of the black
        boolean cut = shot.id() == ShotId.IMPACT;
        double in = cut ? 1 : (double) frame / FADE_FRAMES;
        double out = (double) (shot.frames() - frame) / FADE_FRAMES;
        stage.veil(g2, Color.black, 1 - Math.min(in, out));
        drawBars(g2);
        drawWords(g2, shot);
    }

    private void drawBars(Graphics2D g2) {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        int tile = game.dimensions().tileSize();
        int bottom = (int) (tile * BOTTOM_BAR_TILES);
        g2.setColor(Color.black);
        g2.fillRect(0, 0, width, (int) (tile * TOP_BAR_TILES));
        g2.fillRect(0, height - bottom, width, bottom);
    }

    private void drawWords(Graphics2D g2, Shot shot) {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        g2.setColor(Color.white);
        int y = shot.id() == ShotId.BLACK ? height / 2
                : height - (int) (game.dimensions().tileSize() * BOTTOM_BAR_TILES) + LINE_HEIGHT;
        for (String line : shot.caption().text().split("\n")) {
            g2.drawString(line, UiDraw.centeredX(g2, line, width), y);
            y += LINE_HEIGHT;
        }
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, KEYS_FONT_SIZE));
        g2.setColor(KEYS);
        g2.drawString(StoryText.SCENE_KEYS.text(), UiDraw.rightAlignedX(g2, StoryText.SCENE_KEYS.text(), width - MARGIN),
                (int) (game.dimensions().tileSize() * TOP_BAR_TILES) - MARGIN);
    }
}
