package domain.usecase;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.gateways.AudioPort;
import domain.model.gateways.DisplayPort;
import domain.model.gateways.GameEvents;
import domain.model.gateways.InputPort;
import domain.model.gateways.MapLoader;
import domain.model.rules.CombatRules;
import domain.model.rules.LevelingRules;
import domain.model.rules.TradeRules;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.ItemCatalog;
import domain.usecase.rules.StandardCombatRules;
import domain.usecase.rules.StandardLevelingRules;
import domain.usecase.rules.StandardTradeRules;
import domain.usecase.save.PlayTime;
import domain.usecase.save.PlayerSave;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.save.WorldSave;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.time.GameClock;
import domain.usecase.time.RainSounds;
import domain.usecase.time.Weather;
import domain.usecase.world.NightShift;
import domain.usecase.world.AssetSetter;
import domain.usecase.world.CollisionChecker;
import domain.usecase.world.EventHandler;
import domain.usecase.world.PathFinder;
import domain.usecase.world.TileBreaker;
import domain.usecase.world.TileMap;
import domain.usecase.world.World;

/**
 * Everything the game logic works with: sizes, world, rules, use cases and
 * the ports to the outside. It has no Swing in it: the window (applications.app) builds
 * it and the presentation (infrastructure) reads it.
 *
 * Services with clear needs (collisions, path finding) get only those parts
 * in their constructors; entities and input handlers receive the context.
 */
public final class GameContext {

    // Tile numbers that exist; the tile table of the presentation fills which ones are solid
    public static final int TILE_KINDS = 50;

    public final GameDimensions dimensions;
    public final World world = new World();
    public final TileMap tileMap;
    public final UiState ui;

    // GAME RULES (domain), typed by their contract
    public final CombatRules combatRules = new StandardCombatRules();
    public final LevelingRules levelingRules = new StandardLevelingRules();
    public final TradeRules tradeRules = new StandardTradeRules();

    // PORTS
    public final AudioPort audio;
    public final GameEvents events;
    public final InputPort input;
    public final MapLoader mapLoader;
    public final SettingsUseCase settings;
    private final DisplayPort display;

    // SERVICES
    public final CollisionChecker collisionChecker;
    public final PathFinder pathFinder;
    public final TileBreaker tileBreaker;
    private EventHandler eventHandler;
    private AssetSetter assetSetter;
    private Player player;
    private final PlayTime playTime = new PlayTime();
    private final GameClock clock = new GameClock();
    private final Weather weather = new Weather(new Random());
    private final RainSounds rainSounds;
    private final NightShift nightShift = new NightShift(this, new Random());
    private SaveGameUseCase saves;

    private GameContext(GameDimensions dimensions, GamePorts ports, UiState ui, GameEvents events) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.ui = Objects.requireNonNull(ui, "ui");
        this.events = Objects.requireNonNull(events, "events");
        this.audio = ports.audio();
        this.input = ports.input();
        this.mapLoader = ports.storage().maps();
        this.settings = new SettingsUseCase(ports.settings(), ports.audio());
        this.display = ports.settings().display();
        this.tileMap = new TileMap(World.MAX_MAPS, TILE_KINDS);
        this.collisionChecker = new CollisionChecker(dimensions, tileMap, world, this::player);
        this.pathFinder = new PathFinder(dimensions, tileMap, world);
        this.tileBreaker = new TileBreaker(tileMap, this::loadAllMaps);
        this.rainSounds = new RainSounds(weather, events, this::isOutside);
    }

    /**
     * Builds the game: loads every map and creates the player.
     *
     * @param dimensions sizes, not null
     * @param ports      the outside world, not null
     * @param ui         what the screen shows, not null
     * @param events     where the world reports what happens, not null
     * @throws NullPointerException if an argument is null
     * @throws domain.model.exceptions.TechnicalException if a map cannot be loaded
     */
    public static GameContext create(GameDimensions dimensions, GamePorts ports, UiState ui, GameEvents events) {
        GameContext game = new GameContext(dimensions, Objects.requireNonNull(ports, "ports"), ui, events);
        game.loadAllMaps();
        game.eventHandler = new EventHandler(game);
        game.assetSetter = new AssetSetter(game);
        game.player = new Player(game);
        game.saves = game.createSaves(ports.storage());
        return game;
    }

    // Every part of the game that is kept in saved games; the world first: the player is placed in it
    private SaveGameUseCase createSaves(StoragePorts storage) {
        ItemCatalog catalog = new ItemCatalog(this);
        return new SaveGameUseCase(storage.saves(), storage.thumbnails(),
                List.of(tileBreaker, new WorldSave(this, catalog), new PlayerSave(this, catalog), playTime, clock),
                Clock.systemDefaultZone());
    }

    public Player player() {
        return player;
    }

    public EventHandler eventHandler() {
        return eventHandler;
    }

    public AssetSetter assetSetter() {
        return assetSetter;
    }

    /** Saving the game in a slot and loading it back. */
    public SaveGameUseCase saves() {
        return saves;
    }

    /** How long the current game has been played. */
    public PlayTime playTime() {
        return playTime;
    }

    /** The weather of the world: clear or raining. */
    /** @return who goes home and which zombies rise at night */
    public NightShift nightShift() {
        return nightShift;
    }

    public Weather weather() {
        return weather;
    }

    /** @return true if it is raining where the player is (indoors it never rains) */
    public boolean isRainingHere() {
        return weather.isRaining() && isOutside();
    }

    /** @return true if it is night (or dark enough) where the player is: indoors it never is */
    public boolean isDarkHere() {
        return isOutside() && clock.daylight().playerLightShows();
    }

    /** @return true if the player's flashlight is lit: it is dark and they carry one */
    public boolean isFlashlightOn() {
        return isDarkHere() && player.hasFlashlight();
    }

    private boolean isOutside() {
        return world.currentMap() == GameMap.WORLD.ordinal();
    }

    /** The time of day in the game's world. */
    public GameClock clock() {
        return clock;
    }

    /** (Re)reads the tile layout of a map through the MapLoader port. */
    public void loadMap(GameMap map) {
        tileMap.setLayout(map.ordinal(), mapLoader.load(map));
    }

    private void loadAllMaps() {
        for (GameMap map : GameMap.values()) {
            loadMap(map);
        }
    }

    /** Places every item, NPC, monster and interactive tile of every map. */
    public void placeAllEntities() {
        nightShift.reset();
        assetSetter.placeObjects();
        assetSetter.placeNpcs();
        assetSetter.placeMonsters();
        assetSetter.placeInteractiveTiles();
    }

    /** Ends the game: closes the window. */
    public void quit() {
        display.close();
    }

    /** After game over: back to the start with full life; monsters and NPCs come back. */
    public void retry() {
        player.setDefaultPositions();
        player.restoreLifeAndMana();
        assetSetter.placeNpcs();
        assetSetter.placeMonsters();
    }

    /** Back to the title screen: everything starts again from zero. */
    public void restart() {
        tileBreaker.reset();
        player.setDefaultValues();
        player.setDefaultPositions();
        player.restoreLifeAndMana();
        player.setItems();
        placeAllEntities();
        playTime.reset();
        clock.reset();
        weather.reset();
    }

    /** One frame of game logic while playing. */
    public void updateWorld() {
        player.update();
        playTime.tick();
        clock.tick();
        rainSounds.update();
        nightShift.update();
        ui.update();
        world.update();
    }
}
