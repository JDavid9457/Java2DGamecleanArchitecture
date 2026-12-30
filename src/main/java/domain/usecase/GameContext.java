package domain.usecase;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

import domain.model.errand.ErrandLog;
import domain.model.exploration.ExploredMap;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.gateways.AudioPort;
import domain.model.gateways.DisplayPort;
import domain.model.gateways.GameEvents;
import domain.model.gateways.InputPort;
import domain.model.gateways.MapLoader;
import domain.model.pathfinding.GridPoint;
import domain.model.quest.QuestLog;
import domain.model.rules.CombatRules;
import domain.model.rules.LevelingRules;
import domain.model.rules.TradeRules;
import domain.model.vehicle.TruckState;
import domain.usecase.cutscene.CutscenePlayer;
import domain.usecase.cutscene.PlaneCrash;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.PlayerSurroundings;
import domain.usecase.entity.Surroundings;
import domain.usecase.entity.Trader;
import domain.usecase.hack.Hacking;
import domain.usecase.input.GameControls;
import domain.usecase.input.SlotsInput;
import domain.usecase.input.TradeInput;
import domain.usecase.input.UiState;
import domain.usecase.input.WorkshopInput;
import domain.usecase.item.Item;
import domain.usecase.item.ItemCatalog;
import domain.usecase.map.TileBreaker;
import domain.usecase.map.TileMap;
import domain.usecase.monster.Robot;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.quest.Story;
import domain.usecase.quest.StoryGuide;
import domain.usecase.rules.StandardCombatRules;
import domain.usecase.rules.StandardLevelingRules;
import domain.usecase.rules.StandardTradeRules;
import domain.usecase.save.AllySave;
import domain.usecase.save.ErrandSave;
import domain.usecase.save.ExplorationSave;
import domain.usecase.save.PlayTime;
import domain.usecase.save.PlayerSave;
import domain.usecase.save.QuestSave;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.save.TruckSave;
import domain.usecase.save.WorldSave;
import domain.usecase.save.WorldToSave;
import domain.usecase.scene.AssetSetter;
import domain.usecase.scene.Companions;
import domain.usecase.scene.EventHandler;
import domain.usecase.scene.NightShift;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.text.GameText;
import domain.usecase.time.Appetite;
import domain.usecase.time.GameClock;
import domain.usecase.time.RainSounds;
import domain.usecase.time.Weather;
import domain.usecase.view.ScreenView;
import domain.usecase.view.WorldView;
import domain.usecase.workshop.Workshop;
import domain.usecase.world.CollisionChecker;
import domain.usecase.world.PathFinder;
import domain.usecase.world.World;

/**
 * Everything the game logic works with: sizes, world, rules, use cases and
 * the ports to the outside. It has no Swing in it: the window (applications.app) builds
 * it and the presentation (infrastructure) reads it.
 *
 * Only the window sees it whole. Everybody else receives one of the small
 * contracts it fulfils: entities their {@link Surroundings}, the player
 * {@link PlayerSurroundings}, the input {@link GameControls}, the saved games
 * {@link WorldToSave} and the drawing {@link WorldView} or {@link ScreenView}.
 */
public final class GameContext implements PlayerSurroundings, WorldToSave, GameControls, WorldView, ScreenView {

    // How far from the player the map is drawn
    private static final int SIGHT_TILES = 8;

    private final GameDimensions dimensions;
    private final World world = new World();
    private final TileMap tileMap;
    private final UiState ui;

    // GAME RULES (domain), typed by their contract
    private final CombatRules combatRules = new StandardCombatRules();
    private final LevelingRules levelingRules = new StandardLevelingRules();
    private final TradeRules tradeRules = new StandardTradeRules();

    // PORTS
    private final AudioPort audio;
    private final GameEvents events;
    private final InputPort input;
    private final MapLoader mapLoader;
    private final SettingsUseCase settings;
    private final DisplayPort display;

    // SERVICES
    private final CollisionChecker collisionChecker;
    private final PathFinder pathFinder;
    private final TileBreaker tileBreaker;
    private EventHandler eventHandler;
    private AssetSetter assetSetter;
    private Player player;
    private final ExploredMap explored = new ExploredMap();
    private final ErrandLog errands = new ErrandLog();
    private final QuestLog quests = new QuestLog();
    private final Story story = new Story(this);
    private final StoryGuide guide = new StoryGuide(this);
    private final CutscenePlayer cutscene;
    private final TruckState truck = new TruckState();
    private final PlayTime playTime = new PlayTime();
    private final GameClock clock = new GameClock();
    private final Weather weather = new Weather(new Random());
    private final RainSounds rainSounds;
    private final NightShift nightShift = new NightShift(this, clock, new Random());
    private final Appetite appetite = new Appetite(this, clock);
    private final Hacking hacking = new Hacking(this, new Random());
    private final Workshop workshop = new Workshop(this);
    private final ItemCatalog items;
    private SaveGameUseCase saves;

    private GameContext(GameDimensions dimensions, GamePorts ports, UiState ui, GameEvents events) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.ui = Objects.requireNonNull(ui, "ui");
        this.events = Objects.requireNonNull(events, "events");
        this.items = new ItemCatalog(events);
        this.cutscene = new CutscenePlayer(events);
        this.audio = ports.audio();
        this.input = ports.input();
        this.mapLoader = ports.storage().maps();
        this.settings = new SettingsUseCase(ports.settings(), ports.audio());
        this.display = ports.settings().display();
        this.tileMap = new TileMap(World.MAX_MAPS, TileMap.TILE_KINDS);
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
        game.eventHandler = new EventHandler(game, ui, () -> game.assetSetter.bringMonstersBack());
        game.assetSetter = new AssetSetter(game, game.mapLoader);
        game.player = new Player(game);
        game.saves = game.createSaves(ports.storage());
        return game;
    }

    // Every part of the game that is kept in saved games; the world first: the player is placed in it
    private SaveGameUseCase createSaves(StoragePorts storage) {
        return new SaveGameUseCase(storage.saves(), storage.thumbnails(),
                List.of(tileBreaker, new WorldSave(this, items), new AllySave(this, kind -> kind.build(this)),
                        new PlayerSave(this, items), new ExplorationSave(explored), new ErrandSave(errands),
                        new TruckSave(truck), new QuestSave(quests),
                        playTime, clock),
                Clock.systemDefaultZone());
    }

    @Override
    public GameDimensions dimensions() {
        return dimensions;
    }

    @Override
    public World world() {
        return world;
    }

    @Override
    public TileMap tileMap() {
        return tileMap;
    }

    @Override
    public UiState ui() {
        return ui;
    }

    @Override
    public CombatRules combatRules() {
        return combatRules;
    }

    @Override
    public LevelingRules levelingRules() {
        return levelingRules;
    }

    @Override
    public TradeRules tradeRules() {
        return tradeRules;
    }

    @Override
    public AudioPort audio() {
        return audio;
    }

    @Override
    public GameEvents events() {
        return events;
    }

    @Override
    public InputPort input() {
        return input;
    }

    @Override
    public SettingsUseCase settings() {
        return settings;
    }

    @Override
    public CollisionChecker collisionChecker() {
        return collisionChecker;
    }

    @Override
    public ExploredMap explored() {
        return explored;
    }

    @Override
    public ErrandLog errands() {
        return errands;
    }

    @Override
    public QuestLog quests() {
        return quests;
    }

    @Override
    public StoryGuide guide() {
        return guide;
    }

    @Override
    public CutscenePlayer cutscene() {
        return cutscene;
    }

    @Override
    public TruckState truck() {
        return truck;
    }

    @Override
    public PathFinder pathFinder() {
        return pathFinder;
    }

    @Override
    public TileBreaker tileBreaker() {
        return tileBreaker;
    }

    @Override
    public void checkMapEvents() {
        if (!story.fillCanteen()) {
            eventHandler.checkEvent();
        }
    }

    @Override
    public void takePlayerTo(TileLocation place, SoundId sound) {
        eventHandler.takePlayerTo(place, sound);
    }

    @Override
    public void callCompanions() {
        new Companions(this).travel(() -> { });
    }

    @Override
    public Workshop workshop() {
        return workshop;
    }

    @Override
    public void openWorkshop(Item first) {
        if (workshop.open(first)) {
            WorkshopInput.open(ui);
        } else {
            events.showMessage(GameText.NO_WEAPON_TO_IMPROVE.text());
        }
    }

    @Override
    public void openSaveSlots() {
        SlotsInput.openToSave(ui, saves);
    }

    @Override
    public void openTradeWith(Trader merchant) {
        ui.merchant = Objects.requireNonNull(merchant, "merchant");
        ui.subState = TradeInput.SELECT;
        ui.selectedOption = TradeInput.BUY_OPTION;
        events.openTrade();
    }

    @Override
    public int transitionAlpha() {
        return eventHandler.getTransitionAlpha();
    }

    @Override
    public void reloadMap() {
        loadMap(GameMap.byIndex(world.currentMap()));
    }

    @Override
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
    @Override
    public SaveGameUseCase saves() {
        return saves;
    }

    /** How long the current game has been played. */
    public PlayTime playTime() {
        return playTime;
    }

    /** @return who goes home and which zombies rise at night */
    public NightShift nightShift() {
        return nightShift;
    }

    @Override
    public Hacking hacking() {
        return hacking;
    }

    @Override
    public Optional<GridPoint> markedPlace() {
        return hacking.markedPlace();
    }

    @Override
    public Optional<Entity> robotToHack() {
        return hacking.inReach();
    }

    @Override
    public boolean isPlayerBusy() {
        return ui.state() == GameState.HACKING;
    }

    /** The weather of the world: clear or raining. */
    @Override
    public Weather weather() {
        return weather;
    }

    /** @return true if it is raining where the player is (indoors it never rains) */
    @Override
    public boolean isRainingHere() {
        return weather.isRaining() && isOutside();
    }

    /** @return true if it is night (or dark enough) where the player is: in the houses it never is, in the mine always */
    @Override
    public boolean isDarkHere() {
        return isUnderground() || isOutside() && clock.daylight().playerLightShows();
    }

    /** @return true if the player's flashlight is lit: it is dark and they carry one */
    @Override
    public boolean isFlashlightOn() {
        return isDarkHere() && (player.hasFlashlight() || player.isDriving());
    }

    private boolean isUnderground() {
        return world.currentMap() == GameMap.GOLD_MINE.ordinal();
    }

    private boolean isOutside() {
        return world.currentMap() == GameMap.WORLD.ordinal();
    }

    /** The time of day in the game's world. */
    @Override
    public GameClock clock() {
        return clock;
    }

    // (Re)reads the tile layout of a map through the MapLoader port
    private void loadMap(GameMap map) {
        tileMap.setLayout(map.ordinal(), mapLoader.load(map));
    }

    private void loadAllMaps() {
        for (GameMap map : GameMap.values()) {
            loadMap(map);
        }
    }

    /** Places every item, NPC, monster and interactive tile of every map. */
    @Override
    public void placeAllEntities() {
        nightShift.reset();
        appetite.reset();
        assetSetter.placeObjects();
        assetSetter.placeNpcs();
        assetSetter.placeMonsters();
        assetSetter.placeInteractiveTiles();
    }

    /** Ends the game: closes the window. */
    @Override
    public void quit() {
        display.close();
    }

    @Override
    public void beginStory() {
        restart();
        story.begin();
        audio.stopMusic();
        ui.changeState(GameState.CUTSCENE);
        cutscene.play(PlaneCrash.SHOTS, () -> {
            ui.changeState(GameState.PLAY);
            audio.playMusic(SoundId.MAIN_THEME);
        });
    }

    /** After game over: back to the start, or to the refuge during the story, with full life; monsters and NPCs come back. */
    @Override
    public void retry() {
        new Companions(this).travel(this::goBackToTheStart);
        player.restoreLifeAndMana();
        assetSetter.placeNpcs();
        assetSetter.bringMonstersBack();
    }

    private void goBackToTheStart() {
        player.setDefaultPositions();
        if (quests.isRunning()) {
            story.wakeUp();
        }
    }

    /** Back to the title screen: everything starts again from zero. */
    @Override
    public void restart() {
        tileBreaker.reset();
        player.setDefaultValues();
        player.setDefaultPositions();
        player.restoreLifeAndMana();
        player.belongings().setItems();
        placeAllEntities();
        playTime.reset();
        clock.reset();
        explored.clear();
        errands.clear();
        quests.clear();
        truck.clear();
        weather.reset();
        hacking.reset();
    }

    /** One frame of game logic while playing. With the phone covering the game, all waits. */
    public void updateWorld() {
        if (hacking.phase().coversTheGame()) {
            hacking.tick();
            return;
        }
        player.update();
        lookAround();
        playTime.tick();
        clock.tick();
        rainSounds.update();
        nightShift.update();
        appetite.update();
        ui.update();
        world.update();
        // Whatever has just opened a window is read first
        if (ui.state() == GameState.PLAY) {
            story.update();
        }
        updateHacking();
    }

    // What the player sees goes on the map
    private void lookAround() {
        int tile = dimensions.tileSize();
        explored.reveal(world.currentMap(), new GridPoint((player.worldX() + tile / 2) / tile,
                (player.worldY() + tile / 2) / tile), SIGHT_TILES);
    }

    // Another screen on top (a level up, game over) puts the phone away
    private void updateHacking() {
        if (!isPlayerBusy()) {
            hacking.cancel();
        }
        hacking.tick();
        if (isPlayerBusy() && !hacking.isActive()) {
            ui.changeState(GameState.PLAY);
        }
    }
}
