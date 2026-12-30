package domain.usecase.quest;

import java.util.Objects;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.hack.gateway.Hackable;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.monster.RobotUseCase;

/** The first act as it is played: it begins in the refuge, and notices what the player does. */
public class StoryUseCase {

    /** Beside the bed, in the refuge. */
    static final TileLocation BED = new TileLocation(GameMap.ROGELIO_REFUGE.ordinal(), 6, 2);
    // The robot is not seen appearing: the player is this far, or under a roof
    private static final int OUT_OF_SIGHT_TILES = 14;
    private static final int WORLD = GameMap.WORLD.ordinal();

    private final Surroundings game;

    /** @param game the place, not null */
    public StoryUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** The player wakes up in the refuge days after the crash, with nothing. */
    public void begin() {
        game.quests().goTo(QuestStep.WAKE_UP);
        game.player().belongings().loseEverything();
        wakeUp();
    }

    /**
     * The player opens their eyes, at the beginning and whenever they fall: in the refuge, or where they were locked
     * in.
     */
    public void wakeUp() {
        int tile = game.dimensions().tileSize();
        TileLocation place = new LabEscapeUseCase(game).isLockedIn() ? LabEscapeUseCase.LANDING : BED;
        game.world().goToMap(place.map());
        game.player().moveTo(place.col() * tile, place.row() * tile);
        game.player().face(Direction.DOWN);
    }

    /** One frame of play. */
    public void update() {
        if (game.quests().isAt(QuestStep.TAKE_GUN)) {
            new GunHuntUseCase(game).update();
        } else if (game.quests().isAt(QuestStep.HACK_ROBOT)) {
            lookForTheRobot();
        } else if (game.quests().isAt(QuestStep.CARRY_PANEL) || game.quests().isAt(QuestStep.CATCH_THIEF)) {
            new PanelRobberyUseCase(game).update();
        } else if (game.quests().step().filter(step -> step.compareTo(QuestStep.REACH_VEGA) >= 0).isPresent()) {
            new LabEscapeUseCase(game).update();
        }
    }

    private void lookForTheRobot() {
        if (Stream.of(game.world().monstersHere()).anyMatch(StoryUseCase::isHacked)) {
            game.quests().advance();
            game.events().playSound(SoundId.FANFARE);
            game.events().showMessage(StoryText.ROBOT_JOINED.text());
        } else if (isOutOfSight() && Stream.of(game.world().monsters[WORLD]).noneMatch(this::isOfTheMeadow)) {
            sendRobot();
        }
    }

    private static boolean isHacked(EntityUseCase monster) {
        return monster instanceof Hackable machine && machine.isUnderControl();
    }

    private boolean isOutOfSight() {
        return game.world().currentMap() != WORLD || tilesToMeadow(game.player()) > OUT_OF_SIGHT_TILES;
    }

    private boolean isOfTheMeadow(EntityUseCase monster) {
        return monster instanceof RobotUseCase robot && !robot.isOnPatrol()
                && tilesToMeadow(monster) <= OUT_OF_SIGHT_TILES;
    }

    private double tilesToMeadow(EntityUseCase entityUseCase) {
        int tile = game.dimensions().tileSize();
        return Math.hypot((double) entityUseCase.worldX() / tile - StoryGuideUseCase.ROBOT_MEADOW.col(),
                (double) entityUseCase.worldY() / tile - StoryGuideUseCase.ROBOT_MEADOW.row());
    }

    private void sendRobot() {
        int tile = game.dimensions().tileSize();
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.moveTo(StoryGuideUseCase.ROBOT_MEADOW.col() * tile, StoryGuideUseCase.ROBOT_MEADOW.row() * tile);
        game.world().addMonster(WORLD, robotUseCase);
    }

    /**
     * Enter has been pressed: with the empty canteen in front of the water, it is filled.
     *
     * @return true if that is what the player did
     */
    public boolean fillCanteen() {
        PlayerUseCase playerUseCase = game.player();
        if (!playerUseCase.isEnterPressed() || !game.quests().isAt(QuestStep.FILL_CANTEEN)
                || !isWaterInFront(playerUseCase)) {
            return false;
        }
        playerUseCase.cancelAttack();
        game.quests().advance();
        game.events().playSound(SoundId.SPLASH);
        game.events().showDialogue(StoryText.CANTEEN_FULL.text());
        return true;
    }

    private boolean isWaterInFront(PlayerUseCase playerUseCase) {
        int tile = game.dimensions().tileSize();
        Box body = playerUseCase.solidBoxInWorld();
        int col = (body.x() + body.width() / 2) / tile + playerUseCase.direction().dx();
        int row = (body.y() + body.height() / 2) / tile + playerUseCase.direction().dy();
        int map = game.world().currentMap();
        return game.tileMap().contains(map, col, row) && game.tileMap().isWater(map, col, row);
    }
}
