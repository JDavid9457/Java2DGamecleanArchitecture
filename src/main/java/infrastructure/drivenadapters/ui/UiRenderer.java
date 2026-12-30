package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.Map;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameState;
import domain.usecase.view.gateway.ScreenView;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.resource.ClasspathResource;
import infrastructure.drivenadapters.save.ThumbnailFiles;
import infrastructure.drivenadapters.ui.cutscene.CutsceneScreen;

/**
 * Draws the screen of the current game state (title, play, menus...).
 * Only drawing: what to show is in the UI state of the game context.
 */
public class UiRenderer {

    private static final String FONT_FILE = "/res/font/x12y16pxMaruMonica.ttf";
    private static final ClasspathResource.Errors FONT_ERRORS = new ClasspathResource.Errors(
            TechnicalErrorMessage.FONT_NOT_FOUND, TechnicalErrorMessage.FONT_NOT_LOADED);

    private final ScreenView game;
    private final Font maruMonica;
    private final Map<GameState, Screen> screens = new EnumMap<>(GameState.class);

    /**
     * @param game    what to draw, not null
     * @param sprites the images, not null
     * @param thumbnails the pictures of the saved games, not null
     * @throws TechnicalException FONT_NOT_FOUND or FONT_NOT_LOADED if the font cannot be loaded
     */
    public UiRenderer(ScreenView game, SpriteRepository sprites, ThumbnailFiles thumbnails) {
        this.game = game;
        this.maruMonica = loadFont();

        PlayerStatusHud hud = new PlayerStatusHud(game, sprites);
        WeaponHud weapon = new WeaponHud(game, sprites);
        InventoryPanel inventory = new InventoryPanel(game, sprites);
        DialogueScreen dialogue = new DialogueScreen(game);

        screens.put(GameState.TITLE, new TitleScreen(game));
        TopRightHud corner = new TopRightHud(new ClockHud(game), weapon, new MoneyHud(game));
        PlayScreen playing = new PlayScreen(game, hud, corner, new MinimapHud(game, sprites));
        screens.put(GameState.PLAY, playing);
        screens.put(GameState.HACKING, new HackScreen(game, playing));
        screens.put(GameState.PAUSE, new PauseScreen(game, hud, corner));
        screens.put(GameState.DIALOGUE, dialogue);
        screens.put(GameState.CHARACTER, new CharacterScreen(game, inventory, sprites));
        screens.put(GameState.WORKSHOP, new WorkshopScreen(game, sprites));
        screens.put(GameState.CRAFTING, new CraftingScreen(game, sprites));
        screens.put(GameState.MAP, new WorldMapScreen(game, sprites));
        screens.put(GameState.OPTIONS, new OptionsScreen(game));
        screens.put(GameState.GRAPHICS, new GraphicsScreen(game));
        screens.put(GameState.SOUND, new SoundScreen(game));
        screens.put(GameState.GAME_OVER, new GameOverScreen(game));
        screens.put(GameState.TRANSITION, new TransitionScreen(game));
        screens.put(GameState.CUTSCENE, new CutsceneScreen(game, sprites));
        screens.put(GameState.TRADE, new TradeScreen(game, dialogue, inventory, sprites));
        addSlots(thumbnails);
    }

    private void addSlots(ThumbnailFiles thumbnails) {
        SlotsScreen slots = new SlotsScreen(game, thumbnails);
        screens.put(GameState.SLOTS, slots);
        screens.put(GameState.SAVE, new SaveScreen(game, slots));
    }

    // Without its font the UI cannot be drawn: a missing font stops the game with a clear error
    private static Font loadFont() {
        return ClasspathResource.read(FONT_FILE, FONT_ERRORS, stream -> Font.createFont(Font.TRUETYPE_FONT, stream));
    }

    public void draw(Graphics2D g2) {
        // Each screen tells again where its options are; old ones must not catch the mouse
        game.ui().clearMenuAreas();
        g2.setFont(maruMonica);
        g2.setColor(Color.white);

        // Menus opened from the title screen have no world behind them: start from black
        if (game.ui().menuOverTitle()) {
            g2.setColor(Color.black);
            g2.fillRect(0, 0, game.dimensions().screenWidth(), game.dimensions().screenHeight());
            g2.setColor(Color.white);
        }

        Screen screen = screens.get(game.ui().state());
        if (screen != null) {
            screen.draw(g2);
        }
    }
}
