package domain.usecase;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

import domain.model.craft.Bench;
import domain.model.errand.ErrandLog;
import domain.model.exploration.ExploredMap;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.DisplayPort;
import domain.model.game.gateway.GameEvents;
import domain.model.game.gateway.InputPort;
import domain.model.map.gateway.MapLoader;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.StoragePorts;
import domain.model.quest.QuestLog;
import domain.model.rules.gateway.CombatRules;
import domain.model.rules.gateway.DifficultyRules;
import domain.model.rules.gateway.LevelingRules;
import domain.model.rules.gateway.TradeRules;
import domain.model.text.GameText;
import domain.model.vehicle.TruckState;
import domain.usecase.craft.CraftingUseCase;
import domain.usecase.cutscene.CutscenePlayerUseCase;
import domain.usecase.cutscene.PlaneCrashUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.TraderUseCase;
import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.hack.HackingUseCase;
import domain.usecase.input.CraftingInputUseCase;
import domain.usecase.input.SlotsInputUseCase;
import domain.usecase.input.TradeInputUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.input.WorkshopInputUseCase;
import domain.usecase.input.gateway.GameControls;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.map.TileBreakerUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.quest.StoryGuideUseCase;
import domain.usecase.quest.StoryUseCase;
import domain.usecase.rules.StandardCombatRulesUseCase;
import domain.usecase.rules.StandardDifficultyRulesUseCase;
import domain.usecase.rules.StandardLevelingRulesUseCase;
import domain.usecase.rules.StandardTradeRulesUseCase;
import domain.usecase.save.AllySaveUseCase;
import domain.usecase.save.ErrandSaveUseCase;
import domain.usecase.save.ExplorationSaveUseCase;
import domain.usecase.save.PlayTimeUseCase;
import domain.usecase.save.PlayerSaveUseCase;
import domain.usecase.save.QuestSaveUseCase;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.save.TruckSaveUseCase;
import domain.usecase.save.WorldSaveUseCase;
import domain.usecase.save.gateway.WorldToSave;
import domain.usecase.scene.AssetSetterUseCase;
import domain.usecase.scene.CompanionsUseCase;
import domain.usecase.scene.EventHandlerUseCase;
import domain.usecase.scene.NightShiftUseCase;
import domain.usecase.scene.WorldLifeUseCase;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.time.AppetiteUseCase;
import domain.usecase.time.GameClockUseCase;
import domain.usecase.time.RainSoundsUseCase;
import domain.usecase.time.WeatherUseCase;
import domain.usecase.view.gateway.ScreenView;
import domain.usecase.view.gateway.WorldView;
import domain.usecase.workshop.WorkshopUseCase;
import domain.usecase.world.CollisionCheckerUseCase;
import domain.usecase.world.PathFinderUseCase;
import domain.usecase.world.WorldUseCase;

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
public final class GameContextUseCase implements PlayerSurroundings, WorldToSave, GameControls, WorldView, ScreenView {

    // How far from the player the map is drawn
    private static final int SIGHT_TILES = 8;

    private final GameDimensions dimensions;
    private final WorldUseCase worldUseCase = new WorldUseCase();
    private final TileMapUseCase tileMapUseCase;
    private final UiStateUseCase ui;

    // GAME RULES (domain), typed by their contract
    private final CombatRules combatRules = new StandardCombatRulesUseCase();
    private final LevelingRules levelingRules = new StandardLevelingRulesUseCase();
    private final DifficultyRules difficultyRules = new StandardDifficultyRulesUseCase();
    private final TradeRules tradeRules = new StandardTradeRulesUseCase();

    // PORTS
    private final AudioPort audio;
    private final GameEvents events;
    private final InputPort input;
    private final MapLoader mapLoader;
    private final SettingsUseCase settings;
    private final DisplayPort display;

    // SERVICES
    private final CollisionCheckerUseCase collisionCheckerUseCase;
    private final PathFinderUseCase pathFinderUseCase;
    private final TileBreakerUseCase tileBreakerUseCase;
    private EventHandlerUseCase eventHandlerUseCase;
    private AssetSetterUseCase assetSetterUseCase;
    private PlayerUseCase playerUseCase;
    private final ExploredMap explored = new ExploredMap();
    private final ErrandLog errands = new ErrandLog();
    private final QuestLog quests = new QuestLog();
    private final StoryUseCase storyUseCase = new StoryUseCase(this);
    private final StoryGuideUseCase guide = new StoryGuideUseCase(this);
    private final CutscenePlayerUseCase cutscene;
    private final TruckState truck = new TruckState();
    private final PlayTimeUseCase playTimeUseCase = new PlayTimeUseCase();
    private final GameClockUseCase clock = new GameClockUseCase();
    private final WeatherUseCase weatherUseCase = new WeatherUseCase(new Random());
    private final RainSoundsUseCase rainSoundsUseCase;
    private final NightShiftUseCase nightShiftUseCase = new NightShiftUseCase(this, clock, new Random());
    private final WorldLifeUseCase worldLifeUseCase = new WorldLifeUseCase(this, clock, new Random());
    private final AppetiteUseCase appetiteUseCase = new AppetiteUseCase(this, clock);
    private final HackingUseCase hackingUseCase = new HackingUseCase(this, new Random());
    private final WorkshopUseCase workshopUseCase = new WorkshopUseCase(this);
    private final CraftingUseCase craftingUseCase;
    private final ItemCatalogUseCase items;
    private SaveGameUseCase saves;

    private GameContextUseCase(GameDimensions dimensions, GamePorts ports, UiStateUseCase ui, GameEvents events) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.ui = Objects.requireNonNull(ui, "ui");
        this.events = Objects.requireNonNull(events, "events");
        this.items = new ItemCatalogUseCase(events);
        this.cutscene = new CutscenePlayerUseCase(events);
        this.audio = ports.audio();
        this.input = ports.input();
        this.mapLoader = ports.storage().maps();
        this.settings = new SettingsUseCase(ports.settings(), ports.audio());
        this.display = ports.settings().display();
        this.craftingUseCase = new CraftingUseCase(this);
        this.tileMapUseCase = new TileMapUseCase(WorldUseCase.MAX_MAPS, TileMapUseCase.TILE_KINDS);
        this.collisionCheckerUseCase = new CollisionCheckerUseCase(dimensions, tileMapUseCase, worldUseCase,
                this::player);
        this.pathFinderUseCase = new PathFinderUseCase(dimensions, tileMapUseCase, worldUseCase);
        this.tileBreakerUseCase = new TileBreakerUseCase(tileMapUseCase, this::loadAllMaps);
        this.rainSoundsUseCase = new RainSoundsUseCase(weatherUseCase, events, this::isOutside);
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
    public static GameContextUseCase create(GameDimensions dimensions, GamePorts ports, UiStateUseCase ui,
            GameEvents events) {
        GameContextUseCase game = new GameContextUseCase(dimensions, Objects.requireNonNull(ports, "ports"), ui,
                events);
        game.loadAllMaps();
        game.eventHandlerUseCase = new EventHandlerUseCase(game, ui, () -> game.assetSetterUseCase.bringMonstersBack());
        game.assetSetterUseCase = new AssetSetterUseCase(game, game.mapLoader);
        game.playerUseCase = new PlayerUseCase(game);
        game.saves = game.createSaves(ports.storage());
        return game;
    }

    // Every part of the game that is kept in saved games; the world first: the player is placed in it
    private SaveGameUseCase createSaves(StoragePorts storage) {
        return new SaveGameUseCase(storage.saves(), storage.thumbnails(),
                List.of(tileBreakerUseCase, new WorldSaveUseCase(this, items), new AllySaveUseCase(this, kind -> kind
                .build(this)),
                        new PlayerSaveUseCase(this, items), new ExplorationSaveUseCase(explored),
                        new ErrandSaveUseCase(errands),
                        new TruckSaveUseCase(truck), new QuestSaveUseCase(quests),
                        playTimeUseCase, clock),
                Clock.systemDefaultZone());
    }

    @Override
    public GameDimensions dimensions() {
        return dimensions;
    }

    @Override
    public WorldUseCase world() {
        return worldUseCase;
    }

    @Override
    public TileMapUseCase tileMap() {
        return tileMapUseCase;
    }

    @Override
    public UiStateUseCase ui() {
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
    public DifficultyRules difficultyRules() {
        return difficultyRules;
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
    public CollisionCheckerUseCase collisionChecker() {
        return collisionCheckerUseCase;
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
    public StoryGuideUseCase guide() {
        return guide;
    }

    @Override
    public CutscenePlayerUseCase cutscene() {
        return cutscene;
    }

    @Override
    public TruckState truck() {
        return truck;
    }

    @Override
    public PathFinderUseCase pathFinder() {
        return pathFinderUseCase;
    }

    @Override
    public TileBreakerUseCase tileBreaker() {
        return tileBreakerUseCase;
    }

    @Override
    public void checkMapEvents() {
        if (!storyUseCase.fillCanteen()) {
            eventHandlerUseCase.checkEvent();
        }
    }

    @Override
    public void takePlayerTo(TileLocation place, SoundId sound) {
        eventHandlerUseCase.takePlayerTo(place, sound);
    }

    @Override
    public void callCompanions() {
        new CompanionsUseCase(this).travel(() -> { });
    }

    @Override
    public WorkshopUseCase workshop() {
        return workshopUseCase;
    }

    @Override
    public CraftingUseCase crafting() {
        return craftingUseCase;
    }

    @Override
    public void openCrafting(Bench bench) {
        craftingUseCase.open(bench);
        CraftingInputUseCase.open(ui);
    }

    @Override
    public void openWorkshop(ItemUseCase first) {
        if (workshopUseCase.open(first)) {
            WorkshopInputUseCase.open(ui);
        } else {
            events.showMessage(GameText.NO_WEAPON_TO_IMPROVE.text());
        }
    }

    @Override
    public void openSaveSlots() {
        SlotsInputUseCase.openToSave(ui, saves);
    }

    @Override
    public void openTradeWith(TraderUseCase merchant) {
        ui.merchant = Objects.requireNonNull(merchant, "merchant");
        ui.subState = TradeInputUseCase.SELECT;
        ui.selectedOption = TradeInputUseCase.BUY_OPTION;
        events.openTrade();
    }

    @Override
    public int transitionAlpha() {
        return eventHandlerUseCase.getTransitionAlpha();
    }

    @Override
    public void reloadMap() {
        loadMap(GameMap.byIndex(worldUseCase.currentMap()));
    }

    @Override
    public PlayerUseCase player() {
        return playerUseCase;
    }

    public EventHandlerUseCase eventHandler() {
        return eventHandlerUseCase;
    }

    public AssetSetterUseCase assetSetter() {
        return assetSetterUseCase;
    }

    /** Saving the game in a slot and loading it back. */
    @Override
    public SaveGameUseCase saves() {
        return saves;
    }

    /** How long the current game has been played. */
    public PlayTimeUseCase playTime() {
        return playTimeUseCase;
    }

    /** @return who goes home and which zombies rise at night */
    public NightShiftUseCase nightShift() {
        return nightShiftUseCase;
    }

    @Override
    public HackingUseCase hacking() {
        return hackingUseCase;
    }

    @Override
    public Optional<GridPoint> markedPlace() {
        return hackingUseCase.markedPlace();
    }

    @Override
    public Optional<EntityUseCase> robotToHack() {
        return hackingUseCase.inReach();
    }

    @Override
    public boolean isPlayerBusy() {
        return ui.state() == GameState.HACKING;
    }

    /** The weather of the world: clear or raining. */
    @Override
    public WeatherUseCase weather() {
        return weatherUseCase;
    }

    /** @return true if it is raining where the player is (indoors it never rains) */
    @Override
    public boolean isRainingHere() {
        return weatherUseCase.isRaining() && isOutside();
    }

    /**
     * @return true if it is night (or dark enough) where the player is: in the houses it never is, in the mine always
     */
    @Override
    public boolean isDarkHere() {
        return isUnderground() || isOutside() && clock.daylight().playerLightShows();
    }

    /** @return true if the player's flashlight is lit: it is dark and they carry one */
    @Override
    public boolean isFlashlightOn() {
        return isDarkHere() && (playerUseCase.hasFlashlight() || playerUseCase.isDriving());
    }

    private boolean isUnderground() {
        return worldUseCase.currentMap() == GameMap.GOLD_MINE.ordinal();
    }

    private boolean isOutside() {
        return worldUseCase.currentMap() == GameMap.WORLD.ordinal();
    }

    /** The time of day in the game's world. */
    @Override
    public GameClockUseCase clock() {
        return clock;
    }

    // (Re)reads the tile layout of a map through the MapLoader port
    private void loadMap(GameMap map) {
        tileMapUseCase.setLayout(map.ordinal(), mapLoader.load(map));
    }

    private void loadAllMaps() {
        for (GameMap map : GameMap.values()) {
            loadMap(map);
        }
    }

    /** Places every item, NPC, monster and interactive tile of every map. */
    @Override
    public void placeAllEntities() {
        nightShiftUseCase.reset();
        appetiteUseCase.reset();
        assetSetterUseCase.placeObjects();
        assetSetterUseCase.placeNpcs();
        assetSetterUseCase.placeMonsters();
        assetSetterUseCase.placeInteractiveTiles();
    }

    /** Ends the game: closes the window. */
    @Override
    public void quit() {
        display.close();
    }

    @Override
    public void beginStory() {
        restart();
        storyUseCase.begin();
        audio.stopMusic();
        ui.changeState(GameState.CUTSCENE);
        cutscene.play(PlaneCrashUseCase.SHOTS, () -> {
            ui.changeState(GameState.PLAY);
            audio.playMusic(SoundId.MAIN_THEME);
        });
    }

    /**
     * After game over: back to the start, or to the refuge during the story, with full life; monsters and NPCs come
     * back.
     */
    @Override
    public void retry() {
        new CompanionsUseCase(this).travel(this::goBackToTheStart);
        playerUseCase.restoreLifeAndMana();
        assetSetterUseCase.placeNpcs();
        assetSetterUseCase.bringMonstersBack();
    }

    private void goBackToTheStart() {
        playerUseCase.setDefaultPositions();
        if (quests.isRunning()) {
            storyUseCase.wakeUp();
        }
    }

    /** Back to the title screen: everything starts again from zero. */
    @Override
    public void restart() {
        tileBreakerUseCase.reset();
        playerUseCase.setDefaultValues();
        playerUseCase.setDefaultPositions();
        playerUseCase.restoreLifeAndMana();
        playerUseCase.belongings().setItems();
        placeAllEntities();
        playTimeUseCase.reset();
        clock.reset();
        explored.clear();
        errands.clear();
        quests.clear();
        truck.clear();
        weatherUseCase.reset();
        hackingUseCase.reset();
    }

    /** One frame of game logic while playing. With the phone covering the game, all waits. */
    public void updateWorld() {
        if (hackingUseCase.phase().coversTheGame()) {
            hackingUseCase.tick();
            return;
        }
        playerUseCase.update();
        lookAround();
        playTimeUseCase.tick();
        clock.tick();
        rainSoundsUseCase.update();
        nightShiftUseCase.update();
        worldLifeUseCase.update();
        appetiteUseCase.update();
        ui.update();
        worldUseCase.update();
        // Whatever has just opened a window is read first
        if (ui.state() == GameState.PLAY) {
            storyUseCase.update();
        }
        updateHacking();
    }

    // What the player sees goes on the map
    private void lookAround() {
        int tile = dimensions.tileSize();
        explored.reveal(worldUseCase.currentMap(), new GridPoint((playerUseCase.worldX() + tile / 2) / tile,
                (playerUseCase.worldY() + tile / 2) / tile), SIGHT_TILES);
    }

    // Another screen on top (a level up, game over) puts the phone away
    private void updateHacking() {
        if (!isPlayerBusy()) {
            hackingUseCase.cancel();
        }
        hackingUseCase.tick();
        if (isPlayerBusy() && !hackingUseCase.isActive()) {
            ui.changeState(GameState.PLAY);
        }
    }
}
