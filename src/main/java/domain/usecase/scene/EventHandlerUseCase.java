package domain.usecase.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.game.gateway.GameEvents;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.input.UiStateUseCase;

/**
 * Things that happen when the player steps on certain tiles: a pit, a
 * healing pool, the stairs between maps and the merchant's counter.
 */
public class EventHandlerUseCase {

    // The two sides of a door: stepping on one takes the player to the other
    private record Door(TileLocation outside, TileLocation inside) {
    }

    /**
     * One event of the map.
     *
     * @param where  tile that triggers it
     * @param facing direction the player must face, or null for any direction
     * @param action what happens
     */
    private record MapEvent(TileLocation where, Direction facing, Runnable action) {
    }

    // The trigger is a small 2x2 square in the middle of the tile
    private static final int TRIGGER_OFFSET = 23;
    private static final int TRIGGER_SIZE = 2;
    // Part of a tile to walk away for an event to be ready again: a single step, even a short one, is enough
    private static final double STEPPED_OFF = 0.75;
    // How many frames the fade to black lasts before changing map
    private static final int TRANSITION_FRAMES = 50;
    // The black fade gets this much more opaque each frame, up to fully opaque
    private static final int FADE_STEP = 5;
    private static final int OPAQUE = 255;

    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int INTERIOR = GameMap.INTERIOR.ordinal();
    private static final TileLocation PIT = new TileLocation(WORLD, 49, 30);
    private static final TileLocation HEALING_POOL = new TileLocation(WORLD, 49, 19);
    private static final List<Door> DOORS = List.of(
            new Door(new TileLocation(WORLD, 43, 48), new TileLocation(INTERIOR, 12, 13)),
            new Door(new TileLocation(WORLD, 54, 45), new TileLocation(GameMap.HOUSE_FAMILY.ordinal(), 4, 7)),
            new Door(new TileLocation(WORLD, 59, 45), new TileLocation(GameMap.HOUSE_OLD_MAN.ordinal(), 4, 7)),
            new Door(new TileLocation(WORLD, 64, 45), new TileLocation(GameMap.HOUSE_WORKSHOP.ordinal(), 4, 7)),
            new Door(new TileLocation(WORLD, 57, 38), new TileLocation(GameMap.GOLD_MINE.ordinal(), 13, 21)),
            new Door(new TileLocation(WORLD, 39, 63), new TileLocation(GameMap.LABORATORY.ordinal(), 11, 14)),
            new Door(new TileLocation(WORLD, 35, 67), new TileLocation(GameMap.TOWN_FARM.ordinal(), 4, 7)),
            new Door(new TileLocation(WORLD, 43, 67), new TileLocation(GameMap.TOWN_COTTAGE.ordinal(), 4, 7)),
            new Door(new TileLocation(WORLD, 43, 74), new TileLocation(GameMap.RESTAURANT.ordinal(), 5, 7)),
            new Door(new TileLocation(WORLD, 35, 41), new TileLocation(GameMap.HOSPITAL.ordinal(), 7, 9)),
            new Door(new TileLocation(WORLD, 62, 52), new TileLocation(GameMap.ARMORY.ordinal(), 5, 7)),
            new Door(new TileLocation(WORLD, 54, 28), new TileLocation(GameMap.ROGELIO_REFUGE.ordinal(), 4, 7)));
    // The merchant is spoken to from the other side of the counter
    private static final TileLocation MERCHANT_COUNTER = new TileLocation(INTERIOR, 12, 9);

    private final Surroundings game;
    private final UiStateUseCase ui;
    private final Runnable bringMonstersBack;
    private final CompanionsUseCase companionsUseCase;
    private final GameEvents events;
    private final List<MapEvent> mapEvents;

    private int previousEventX;
    private int previousEventY;
    private boolean canTouchEvent = true;
    private TileLocation teleportTarget;
    private int transitionCounter = 0;

    public EventHandlerUseCase(Surroundings game, UiStateUseCase ui, Runnable bringMonstersBack) {
        this.game = game;
        this.ui = Objects.requireNonNull(ui, "ui");
        this.bringMonstersBack = Objects.requireNonNull(bringMonstersBack, "bringMonstersBack");
        this.events = game.events();
        this.companionsUseCase = new CompanionsUseCase(game);
        // Checked in this order; only the first one that matches happens
        mapEvents = new ArrayList<>(List.of(
                new MapEvent(PIT, Direction.RIGHT, this::damagePit),
                new MapEvent(HEALING_POOL, Direction.UP, this::healingPool),
                new MapEvent(MERCHANT_COUNTER, Direction.UP, () -> speak(game.world().npcs[INTERIOR][0]))));
        for (Door door : DOORS) {
            mapEvents.add(new MapEvent(door.outside(), null, () -> takePlayerTo(door.inside(), SoundId.STAIRS)));
            mapEvents.add(new MapEvent(door.inside(), null, () -> takePlayerTo(door.outside(), SoundId.STAIRS)));
        }
    }

    /** Called every frame while playing: runs the event under the player, if any. */
    public void checkEvent() {
        // After an event, the player must step off its tile before it can happen again
        int distance = Math.max(Math.abs(game.player().worldX() - previousEventX),
                Math.abs(game.player().worldY() - previousEventY));
        if (distance >= game.dimensions().tileSize() * STEPPED_OFF) {
            canTouchEvent = true;
        }
        if (!canTouchEvent) {
            return;
        }
        for (MapEvent event : mapEvents) {
            if (isTriggered(event)) {
                previousEventX = game.player().worldX();
                previousEventY = game.player().worldY();
                event.action().run();
                return;
            }
        }
    }

    private boolean isTriggered(MapEvent event) {
        TileLocation where = event.where();
        if (where.map() != game.world().currentMap()) {
            return false;
        }
        if (event.facing() != null && event.facing() != game.player().direction()) {
            return false;
        }
        Box trigger = new Box(where.col() * game.dimensions().tileSize() + TRIGGER_OFFSET,
                where.row() * game.dimensions().tileSize() + TRIGGER_OFFSET, TRIGGER_SIZE, TRIGGER_SIZE);
        return game.player().solidBoxInWorld().intersects(trigger);
    }

    private void damagePit() {
        events.playSound(SoundId.RECEIVE_DAMAGE);
        events.showDialogue(GameText.FELL_INTO_PIT.text());
        game.player().life().drain(1);
        canTouchEvent = false;
    }

    private void healingPool() {
        if (game.player().isEnterPressed()) {
            game.player().cancelAttack();
            events.playSound(SoundId.POWER_UP);
            events.showDialogue(GameText.HEALING_POOL.text());
            game.player().life().refill();
            game.player().mana().refill();
            bringMonstersBack.run();
        }
    }

    /**
     * The screen goes dark and the player appears in another place.
     *
     * @param place where, not null
     * @param sound how it sounds, not null
     */
    public void takePlayerTo(TileLocation place, SoundId sound) {
        teleportTarget = Objects.requireNonNull(place, "place");
        ui.changeState(GameState.TRANSITION);
        canTouchEvent = false;
        events.playSound(sound);
    }

    private void speak(EntityUseCase entityUseCase) {
        if (game.player().isEnterPressed()) {
            game.player().cancelAttack();
            entityUseCase.speak();
        }
    }

    /** Called every frame during GameState.TRANSITION: fades out, then moves the player to the new map. */
    public void updateTransition() {
        transitionCounter++;
        if (transitionCounter <= TRANSITION_FRAMES) {
            return;
        }
        transitionCounter = 0;
        TileLocation target = Objects.requireNonNull(teleportTarget, "transition without a target");

        ui.changeState(GameState.PLAY);
        companionsUseCase.travel(() -> {
            game.world().goToMap(target.map());
            game.player().moveTo(game.dimensions().tileSize() * target.col(),
                    game.dimensions().tileSize() * target.row());
        });
        previousEventX = game.player().worldX();
        previousEventY = game.player().worldY();
    }

    /** Opacity (0-255) of the black fade for the current transition frame. */
    public int getTransitionAlpha() {
        return Math.min(transitionCounter * FADE_STEP, OPAQUE);
    }
}
