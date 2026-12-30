package applications.app;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Optional;

import javax.swing.JFrame;
import javax.swing.JPanel;

import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.gateway.AudioPort;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.UiStateUseCase;

import infrastructure.drivenadapters.audio.JavaSoundAudio;
import infrastructure.drivenadapters.config.FileConfigRepository;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.render.TileManager;
import infrastructure.drivenadapters.render.WorldRenderer;
import infrastructure.drivenadapters.save.FileSaveGameRepository;
import infrastructure.drivenadapters.save.ThumbnailFiles;
import infrastructure.drivenadapters.text.ResourceTextRepository;
import infrastructure.drivenadapters.ui.ScreenGameEvents;
import infrastructure.drivenadapters.ui.UiRenderer;
import infrastructure.drivenadapters.window.Letterbox;
import infrastructure.drivenadapters.window.SwingDisplay;
import infrastructure.entrypoints.input.PlayerInput;
import infrastructure.entrypoints.keyboard.KeyHandler;
import infrastructure.entrypoints.loop.GameLoop;
import infrastructure.entrypoints.mouse.MouseHandler;

/**
 * The Swing panel the game is drawn on, and the place where all the parts of
 * the game are created and connected (composition root). It only owns the
 * window side: the frame buffer and the game loop (full screen and the
 * window size are applied by SwingDisplay). The game
 * itself is the {@link GameContextUseCase}.
 */
public class GamePanel extends JPanel implements GameLoop.Frame {

    private static final long serialVersionUID = 1L;

    // SCREEN SETTINGS: 16x16 pixel art drawn 3 times bigger
    private static final int ORIGINAL_TILE_SIZE = 16;
    private static final int SCALE = 3;
    private static final GameDimensions DIMENSIONS = new GameDimensions(ORIGINAL_TILE_SIZE * SCALE,
            new GridSize(20, 12));

    private static final int FPS = 60;
    // Saved settings, next to where the game is started from
    private static final String CONFIG_FILE = "config.txt";
    // Saved games, one file per slot, in a folder next to the settings
    private static final String SAVES_FOLDER = "saves";

    private final transient GameContextUseCase game;
    private final transient KeyHandler keyHandler = new KeyHandler();
    private final transient MouseHandler mouseHandler = new MouseHandler(this::toGamePoint);
    private final transient InputDispatcherUseCase inputDispatcherUseCase;
    private final transient WorldRenderer worldRenderer;
    private final transient UiRenderer uiRenderer;
    private final transient GameLoop gameLoop = new GameLoop(this, FPS);

    // The frame is drawn on frameBuffer at the game size, then scaled to the panel.
    // worldBuffer remembers the last world frame so paused overlays (map, menus...) do not redraw it.
    private transient BufferedImage frameBuffer;
    private transient Graphics2D g2;
    private transient BufferedImage worldBuffer;
    private transient Graphics2D worldG2;
    private transient GameState lastRenderedState;

    /**
     * @param window the window this panel goes in; its size and full screen follow the settings
     */
    public GamePanel(JFrame window) {
        AudioPort audio = new JavaSoundAudio();
        UiStateUseCase ui = new UiStateUseCase();
        ThumbnailFiles thumbnails = new ThumbnailFiles(Path.of(SAVES_FOLDER), this::worldPicture);
        StoragePorts storage = new StoragePorts(new ResourceMapLoader(), new FileSaveGameRepository(Path
                .of(SAVES_FOLDER)),
                thumbnails);
        GamePorts ports = new GamePorts(audio, storage, new PlayerInput(keyHandler, mouseHandler),
                new SettingsPorts(new FileConfigRepository(Path.of(CONFIG_FILE)), new SwingDisplay(window, this),
                        new ResourceTextRepository()));
        game = GameContextUseCase.create(DIMENSIONS, ports, ui, new ScreenGameEvents(ui, audio));

        var sprites = new SpriteRepository(DIMENSIONS.tileSize());
        TileManager tileManager = new TileManager(game, TileCatalog.definitions());
        inputDispatcherUseCase = new InputDispatcherUseCase(game);
        worldRenderer = new WorldRenderer(game, tileManager, sprites);
        uiRenderer = new UiRenderer(game, sprites, thumbnails);

        this.setPreferredSize(new Dimension(DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight()));
        this.setBackground(Color.black);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyHandler);
        this.addFocusListener(keyHandler);
        this.addMouseListener(mouseHandler);
        this.addMouseMotionListener(mouseHandler);
        this.setFocusable(true); // Needed to receive keyboard input
    }

    // ------------------------------------------------------------------
    // Start up
    // ------------------------------------------------------------------

    /** Applies the saved settings: volumes, and shows the window (full screen or its size). */
    public void loadSettings() {
        game.settings().load();
        game.settings().applyDisplay();
    }

    public void setupGame() {
        game.placeAllEntities();
        worldRenderer.preload();
        game.ui().changeState(GameState.TITLE);

        frameBuffer = new BufferedImage(DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        g2 = (Graphics2D) frameBuffer.getGraphics();
        worldBuffer = new BufferedImage(DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        worldG2 = (Graphics2D) worldBuffer.getGraphics();
        lastRenderedState = null;
    }

    // The world alone, without menus, for the picture of a saved game (called on the game thread)
    private BufferedImage worldPicture() {
        BufferedImage picture = new BufferedImage(DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = picture.createGraphics();
        worldRenderer.draw(graphics);
        graphics.dispose();
        return picture;
    }

    public void startGameThread() {
        gameLoop.start(this::reportCrash);
    }

    // If the game loop crashes, say so instead of leaving a frozen window
    private void reportCrash(Thread thread, Throwable error) {
        CrashReport.show(error);
    }

    // ------------------------------------------------------------------
    // Game loop
    // ------------------------------------------------------------------

    @Override
    public void update() {
        // Apply the keys pressed since the last frame (on this thread, not Swing's)
        inputDispatcherUseCase.processPendingInput();
        game.ui().countFrame();

        if (game.ui().state() == GameState.TRANSITION) {
            game.eventHandler().updateTransition();
        }
        if (game.ui().state() == GameState.CUTSCENE) {
            game.cutscene().tick();
        }
        if (game.ui().state() == GameState.DIALOGUE) {
            game.ui().updateDialogue();
        }
        if (game.ui().worldRuns()) {
            game.updateWorld();
        }
    }

    @Override
    public void render() {
        if (game.ui().showsWorld()) {
            GameState state = game.ui().state();
            if (lastRenderedState == null || state != lastRenderedState
                    || game.ui().worldRuns() || state == GameState.TRANSITION) {
                worldRenderer.draw(worldG2);
            }
            g2.drawImage(worldBuffer, 0, 0, null);
            lastRenderedState = state;
        } else {
            lastRenderedState = game.ui().state();
        }
        uiRenderer.draw(g2);

        // Copy the finished frame to the panel, scaled without stretching (black bars if the shape differs)
        Graphics screen = getGraphics();
        if (screen == null) {
            return; // The window is being rebuilt (full screen on/off): skip this frame
        }
        Rectangle area = Letterbox.fit(getWidth(), getHeight(), DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight());
        drawBars(screen, area);
        ((Graphics2D) screen).setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        screen.drawImage(frameBuffer, area.x, area.y, area.width, area.height, null);
        screen.dispose();
    }

    // The point of the game picture under a point of this panel (empty on the black bars)
    private Optional<Point> toGamePoint(Point panelPoint) {
        Rectangle area = Letterbox.fit(getWidth(), getHeight(), DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight());
        return Letterbox.toGame(panelPoint, area, DIMENSIONS.screenWidth(), DIMENSIONS.screenHeight());
    }

    // Black on the parts of the panel the picture does not cover (empty when the shapes match)
    private void drawBars(Graphics screen, Rectangle area) {
        screen.setColor(Color.BLACK);
        screen.fillRect(0, 0, getWidth(), area.y);
        screen.fillRect(0, area.y + area.height, getWidth(), getHeight() - area.y - area.height);
        screen.fillRect(0, area.y, area.x, area.height);
        screen.fillRect(area.x + area.width, area.y, getWidth() - area.x - area.width, area.height);
    }
}
