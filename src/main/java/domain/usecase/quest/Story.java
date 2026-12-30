package domain.usecase.quest;

import java.util.Objects;
import java.util.stream.Stream;

import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.hack.Hackable;
import domain.model.quest.QuestStep;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.monster.Robot;
import domain.usecase.text.StoryText;

/** The first act as it is played: it begins in the refuge, and notices what the player does. */
public class Story {

    /** Beside the bed, in the refuge. */
    static final TileLocation BED = new TileLocation(GameMap.ROGELIO_REFUGE.ordinal(), 6, 2);
    // The robot is not seen appearing: the player is this far, or under a roof
    private static final int OUT_OF_SIGHT_TILES = 14;
    private static final int WORLD = GameMap.WORLD.ordinal();

    private final Surroundings game;

    /** @param game the place, not null */
    public Story(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** The player wakes up in the refuge days after the crash, with nothing. */
    public void begin() {
        game.quests().goTo(QuestStep.WAKE_UP);
        game.player().belongings().loseEverything();
        wakeUp();
    }

    /** The player opens their eyes, at the beginning and whenever they fall: in the refuge, or where they were locked in. */
    public void wakeUp() {
        int tile = game.dimensions().tileSize();
        TileLocation place = new LabEscape(game).isLockedIn() ? LabEscape.LANDING : BED;
        game.world().goToMap(place.map());
        game.player().moveTo(place.col() * tile, place.row() * tile);
        game.player().face(Direction.DOWN);
    }

    /** One frame of play. */
    public void update() {
        if (game.quests().isAt(QuestStep.TAKE_GUN)) {
            new GunHunt(game).update();
        } else if (game.quests().isAt(QuestStep.HACK_ROBOT)) {
            lookForTheRobot();
        } else if (game.quests().isAt(QuestStep.CARRY_PANEL) || game.quests().isAt(QuestStep.CATCH_THIEF)) {
            new PanelRobbery(game).update();
        } else if (game.quests().step().filter(step -> step.compareTo(QuestStep.REACH_VEGA) >= 0).isPresent()) {
            new LabEscape(game).update();
        }
    }

    private void lookForTheRobot() {
        if (Stream.of(game.world().monstersHere()).anyMatch(Story::isHacked)) {
            game.quests().advance();
            game.events().playSound(SoundId.FANFARE);
            game.events().showMessage(StoryText.ROBOT_JOINED.text());
        } else if (isOutOfSight() && Stream.of(game.world().monsters[WORLD]).noneMatch(this::isOfTheMeadow)) {
            sendRobot();
        }
    }

    private static boolean isHacked(Entity monster) {
        return monster instanceof Hackable machine && machine.isUnderControl();
    }

    private boolean isOutOfSight() {
        return game.world().currentMap() != WORLD || tilesToMeadow(game.player()) > OUT_OF_SIGHT_TILES;
    }

    private boolean isOfTheMeadow(Entity monster) {
        return monster instanceof Robot && tilesToMeadow(monster) <= OUT_OF_SIGHT_TILES;
    }

    private double tilesToMeadow(Entity entity) {
        int tile = game.dimensions().tileSize();
        return Math.hypot((double) entity.worldX() / tile - StoryGuide.ROBOT_MEADOW.col(),
                (double) entity.worldY() / tile - StoryGuide.ROBOT_MEADOW.row());
    }

    private void sendRobot() {
        int tile = game.dimensions().tileSize();
        Robot robot = new Robot(game);
        robot.moveTo(StoryGuide.ROBOT_MEADOW.col() * tile, StoryGuide.ROBOT_MEADOW.row() * tile);
        game.world().addMonster(WORLD, robot);
    }

    /**
     * Enter has been pressed: with the empty canteen in front of the water, it is filled.
     *
     * @return true if that is what the player did
     */
    public boolean fillCanteen() {
        Player player = game.player();
        if (!player.isEnterPressed() || !game.quests().isAt(QuestStep.FILL_CANTEEN) || !isWaterInFront(player)) {
            return false;
        }
        player.cancelAttack();
        game.quests().advance();
        game.events().playSound(SoundId.SPLASH);
        game.events().showDialogue(StoryText.CANTEEN_FULL.text());
        return true;
    }

    private boolean isWaterInFront(Player player) {
        int tile = game.dimensions().tileSize();
        Box body = player.solidBoxInWorld();
        int col = (body.x() + body.width() / 2) / tile + player.direction().dx();
        int row = (body.y() + body.height() / 2) / tile + player.direction().dy();
        int map = game.world().currentMap();
        return game.tileMap().contains(map, col, row) && game.tileMap().isWater(map, col, row);
    }
}
