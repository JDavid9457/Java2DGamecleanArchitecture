package domain.usecase.hack;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPuzzle;
import domain.usecase.entity.Entity;
import domain.usecase.entity.PlayerSurroundings;
import domain.usecase.item.Phone;
import domain.usecase.text.GameText;

/**
 * Getting into a robot with the phone: it finds one in reach that has not
 * noticed the player, sets the code to repeat and, once in, passes on the
 * order. A mistake raises the alarm and locks the phone for a while. The world
 * does not stop meanwhile.
 */
public class Hacking {

    /** How far the phone reaches, in tiles. */
    public static final double REACH_TILES = 2.5;
    /** Arrows of a code. */
    public static final int CODE_LENGTH = 5;
    /** Frames to repeat it. */
    public static final int CODE_FRAMES = 4 * 60;
    /** Frames the phone is locked after a mistake. */
    public static final int LOCK_FRAMES = 10 * 60;

    private static final int FRAMES_PER_SECOND = 60;
    private static final Map<GameAction, Direction> ARROWS = new EnumMap<>(Map.of(
            GameAction.UP, Direction.UP, GameAction.DOWN, Direction.DOWN,
            GameAction.LEFT, Direction.LEFT, GameAction.RIGHT, Direction.RIGHT));

    private final PlayerSurroundings game;
    private final RandomGenerator random;
    // Keys still down since they last counted: the keyboard repeats a held key, and that is not another arrow
    private final Set<GameAction> stillDown = EnumSet.noneOf(GameAction.class);
    private Entity robot;
    private HackPuzzle puzzle;
    private int lockFrames;

    /**
     * @param game   the place where the player and the robots are, not null
     * @param random where the codes come from, not null
     */
    public Hacking(PlayerSurroundings game, RandomGenerator random) {
        this.game = Objects.requireNonNull(game, "game");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * The player takes out the phone. If it cannot be used now, a message says why.
     *
     * @return true if it is getting into a robot
     */
    public boolean start() {
        robot = inReach().orElse(null);
        String problem = robot == null ? whyNot() : null;
        if (problem != null) {
            game.events().showMessage(problem);
            return false;
        }
        puzzle = HackPuzzle.random(CODE_LENGTH, CODE_FRAMES, random);
        stillDown.clear();
        ARROWS.keySet().stream().filter(game.input()::isHeld).forEach(stillDown::add);
        target().connect();
        game.events().playSound(SoundId.BEEP);
        return true;
    }

    /** @return the robot the phone would get into now: the nearest one in reach that has not noticed the player */
    public Optional<Entity> inReach() {
        if (isActive() || lockFrames > 0 || !hasPhone()) {
            return Optional.empty();
        }
        return robotsNear().filter(near -> !((Hackable) near).isOnGuard()).min(Comparator.comparingDouble(this::tilesTo));
    }

    private String whyNot() {
        if (!hasPhone()) {
            return GameText.HACK_NO_PHONE;
        }
        if (lockFrames > 0) {
            return GameText.HACK_LOCKED.formatted(Math.ceilDiv(lockFrames, FRAMES_PER_SECOND));
        }
        return robotsNear().findAny().isPresent() ? GameText.HACK_ON_GUARD : GameText.HACK_NOTHING_NEAR;
    }

    private boolean hasPhone() {
        return game.player().inventory().items().stream().anyMatch(Phone.class::isInstance);
    }

    private Stream<Entity> robotsNear() {
        return Arrays.stream(game.world().monstersHere())
                .filter(monster -> monster instanceof Hackable machine && machine.canBeHacked())
                .filter(monster -> tilesTo(monster) <= REACH_TILES);
    }

    private double tilesTo(Entity monster) {
        return Math.hypot((double) monster.worldX() - game.player().worldX(),
                (double) monster.worldY() - game.player().worldY()) / game.dimensions().tileSize();
    }

    private Hackable target() {
        return (Hackable) robot;
    }

    /**
     * A key is pressed while the code is being entered; only the four arrows count.
     *
     * @param key not null
     */
    public void press(GameAction key) {
        Direction arrow = ARROWS.get(key);
        if (arrow == null || puzzle == null || isChoosing() || !stillDown.add(key)) {
            return;
        }
        HackPuzzle.Status status = puzzle.enter(arrow);
        game.events().playSound(status == HackPuzzle.Status.SOLVED ? SoundId.UNLOCK : SoundId.CURSOR);
        if (status == HackPuzzle.Status.FAILED) {
            fail();
        }
    }

    /** One frame passes, hacking or not. */
    public void tick() {
        if (lockFrames > 0) {
            lockFrames--;
        }
        if (!isActive()) {
            return;
        }
        stillDown.removeIf(key -> !game.input().isHeld(key));
        if (!robot.isAlive() || robot.isDying()) {
            game.events().showMessage(GameText.HACK_LOST);
            end();
        } else if (puzzle.tick() == HackPuzzle.Status.FAILED) {
            fail();
        }
    }

    // The robot notices, and the phone cannot be used again for a while
    private void fail() {
        lockFrames = LOCK_FRAMES;
        game.events().playSound(SoundId.ALARM);
        game.events().showMessage(GameText.HACK_FAILED);
        target().disconnect(true);
        end();
    }

    /** The player puts the phone away; the robot does not notice. */
    public void cancel() {
        if (isActive()) {
            target().disconnect(false);
            end();
        }
    }

    /**
     * The robot is told what to do. Nothing happens unless the code was solved.
     *
     * @param order not null
     */
    public void give(HackOrder order) {
        Objects.requireNonNull(order, "order");
        if (isChoosing()) {
            Hackable hacked = target();
            end();
            hacked.obey(order);
        }
    }

    private void end() {
        robot = null;
        puzzle = null;
    }

    /** Forgets everything: a new game starts. */
    public void reset() {
        end();
        lockFrames = 0;
    }

    /** @return true while the phone is in a robot: entering the code or choosing the order */
    public boolean isActive() {
        return puzzle != null;
    }

    /** @return true once the code is solved, while the player chooses the order */
    public boolean isChoosing() {
        return puzzle != null && puzzle.status() == HackPuzzle.Status.SOLVED;
    }

    /** @return the code being entered; empty if the phone is not in use */
    public Optional<HackPuzzle> puzzle() {
        return Optional.ofNullable(puzzle);
    }
}
