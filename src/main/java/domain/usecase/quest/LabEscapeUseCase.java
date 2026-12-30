package domain.usecase.quest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.pathfinding.GridPoint;
import domain.model.quest.QuestStep;
import domain.model.scene.LandmarkKind;
import domain.model.text.StoryText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.scene.LandmarkUseCase;

/**
 * A few steps from the data center the ground gives way: the player falls into the hidden laboratory where the
 * leak began. Its way out is locked until somebody uses the security console, which also lets out what was
 * locked in; it comes up through a manhole of the town.
 */
public final class LabEscapeUseCase {

    static final TileLocation LANDING = below(3, 11);
    static final TileLocation DOOR = below(30, 7);
    static final TileLocation MANHOLE = new TileLocation(GameMap.WORLD.ordinal(), 37, 71);
    static final TileLocation SINKHOLE = new TileLocation(GameMap.WORLD.ordinal(), 39, 65);
    // What was locked in the dormitory: far from the console, so that nobody sees it appear
    static final List<GridPoint> LOCKED_IN = List.of(new GridPoint(12, 13), new GridPoint(13, 16));

    // Beside the intelligence, for whoever got there before the ground gave way
    private static final TileLocation CORE = new TileLocation(GameMap.LABORATORY.ordinal(), 19, 5);
    private static final double GIVES_WAY_TILES = 2.5;
    private static final int UNDERGROUND = GameMap.LEAK_LAB.ordinal();
    private static final int WORLD = GameMap.WORLD.ordinal();

    private final Surroundings game;

    /** @param game the place, not null */
    public LabEscapeUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    private static TileLocation below(int col, int row) {
        return new TileLocation(GameMap.LEAK_LAB.ordinal(), col, row);
    }

    /** One frame of the story, from the step in which the ground gives way. */
    void update() {
        boolean isBelow = game.world().currentMap() == UNDERGROUND;
        if (game.quests().isAt(QuestStep.REACH_VEGA)) {
            if (isBelow) {
                land();
            } else if (isOnThinGround() && new PanelRobberyUseCase(game).hasPanel()) {
                fall();
            }
            return;
        }
        showSinkhole();
        if (isLockedIn() != isBelow) {
            changePlace(isBelow);
        }
    }

    // Out of the laboratory, or back in it, for whoever is not where the story says
    private void changePlace(boolean isBelow) {
        if (isBelow) {
            game.events().showMessage(StoryText.LAB_ESCAPED.text());
            game.takePlayerTo(MANHOLE, SoundId.STAIRS);
        } else if (isOnThinGround()) {
            fall();
        }
    }

    /** @return true while the player has to find the way out of the laboratory */
    boolean isLockedIn() {
        return game.quests().isAt(QuestStep.UNLOCK_LAB) || game.quests().isAt(QuestStep.LEAVE_LAB);
    }

    private boolean isOnThinGround() {
        return !game.player().isDriving() && (isNear(StoryGuideUseCase.LABORATORY_DOOR) || isNear(CORE));
    }

    private boolean isNear(TileLocation place) {
        double tile = game.dimensions().tileSize();
        return game.world().currentMap() == place.map() && Math.hypot(game.player().worldX() / tile - place.col(),
                game.player().worldY() / tile - place.row()) <= GIVES_WAY_TILES;
    }

    private void fall() {
        game.events().showMessage(StoryText.GROUND_GIVES_WAY.text());
        game.takePlayerTo(LANDING, SoundId.EXPLOSION);
    }

    // It hurts, but nobody dies of it
    private void land() {
        PlayerUseCase playerUseCase = game.player();
        if (playerUseCase.life().current() > 1) {
            playerUseCase.life().drain(1);
        }
        game.quests().advance();
        game.events().playSound(SoundId.RECEIVE_DAMAGE);
        game.events().showDialogue(StoryText.LAB_LANDING.text());
    }

    // The characters of a map are placed again now and then, and the hole is not among them
    private void showSinkhole() {
        EntityUseCase[] things = game.world().npcs[WORLD];
        if (Stream.of(things).anyMatch(LabEscapeUseCase::isSinkhole)) {
            return;
        }
        for (int i = 0; i < things.length; i++) {
            if (things[i] == null) {
                int tile = game.dimensions().tileSize();
                things[i] = new LandmarkUseCase(game, LandmarkKind.SINKHOLE);
                things[i].moveTo(SINKHOLE.col() * tile, SINKHOLE.row() * tile);
                return;
            }
        }
    }

    private static boolean isSinkhole(EntityUseCase thing) {
        return thing instanceof LandmarkUseCase landmarkUseCase && landmarkUseCase.kind() == LandmarkKind.SINKHOLE;
    }

    /**
     * The player uses the security console: the way out is unlocked, and so is the dormitory.
     *
     * @return what the console says; empty if it has nothing new to say
     */
    public Optional<String> useConsole() {
        if (!game.quests().isAt(QuestStep.UNLOCK_LAB)) {
            return Optional.empty();
        }
        game.quests().advance();
        game.events().playSound(SoundId.ALARM);
        LOCKED_IN.forEach(this::letOut);
        return Optional.of(StoryText.LAB_UNLOCKED.text());
    }

    private void letOut(GridPoint place) {
        int tile = game.dimensions().tileSize();
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(place.col() * tile, place.row() * tile);
        game.world().addMonster(UNDERGROUND, zombieUseCase);
    }

    /**
     * The player tries the steel door: once it is unlocked, they go out.
     *
     * @return what happens; empty if it is still locked
     */
    public Optional<String> tryDoor() {
        if (!game.quests().isAt(QuestStep.LEAVE_LAB)) {
            return Optional.empty();
        }
        game.quests().advance();
        game.events().playSound(SoundId.UNLOCK);
        return Optional.of(StoryText.LAB_DOOR_OPEN.text());
    }
}
