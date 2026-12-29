package domain.usecase.hack;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import domain.model.character.Pouch;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPhase;
import domain.model.hack.Hackable;
import domain.model.hack.PasswordPuzzle;
import domain.model.hack.PasswordTerminal;
import domain.model.hack.PuzzleStatus;
import domain.model.hack.SignalPuzzle;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Entity;
import domain.usecase.entity.PlayerSurroundings;
import domain.usecase.item.Phone;
import domain.usecase.text.GameText;

/**
 * The phone: it gets into a robot the player has come up to without being
 * noticed, by guessing its password or lining up its signal (they take turns),
 * and then tells it what to do. Too many mistakes raise the alarm and lock the
 * phone for a while. The world does not stop meanwhile, except while guessing
 * the password: the terminal covers it.
 */
public class Hacking {

    /** How far the phone reaches, in tiles, to get into a robot; once in, it reaches the whole map. */
    public static final double REACH_TILES = 2.5;
    /** Frames each piece of the signal takes to go and come back: each line is faster. */
    public static final List<Integer> SIGNAL = List.of(170, 135, 105);
    /** Words to choose from when guessing the password. */
    public static final int WORDS = 8;
    /** Charges of the laser gun that a repair takes. */
    public static final int REPAIR_CHARGES = 5;
    /** Mistakes that do not raise the alarm. */
    public static final int FORGIVEN = 2;
    /** Frames the phone cannot hack after the alarm. */
    public static final int LOCK_FRAMES = 10 * 60;
    private static final int FRAMES_PER_SECOND = 60;

    private final PlayerSurroundings game;
    private final RandomGenerator random;
    private HackPhase phase = HackPhase.OFF;
    private Entity robot;
    private SignalPuzzle signal;
    private PasswordTerminal terminal;
    // The two ways in take turns
    private boolean signalNext;
    private PlaceMarker marker;
    private int lockFrames;
    // Enter is still down since it last counted: the keyboard repeats a held key, and that is not another press
    private boolean enterDown;

    /**
     * @param game   the place where the player and the robots are, not null
     * @param random where the signals come from, not null
     */
    public Hacking(PlayerSurroundings game, RandomGenerator random) {
        this.game = Objects.requireNonNull(game, "game");
        this.random = Objects.requireNonNull(random, "random");
    }

    // ------------------------------------------------------------------
    // Taking the phone out and putting it away
    // ------------------------------------------------------------------

    /**
     * The player takes out the phone: to hack the robot next to them or, if
     * there is none, to give orders to the one they control. If it is no use
     * now, a message says why.
     *
     * @return true if it is out
     */
    public boolean start() {
        Optional<Entity> free = inReach();
        robot = free.or(this::underControl).orElse(null);
        if (robot == null) {
            game.events().showMessage(whyNot());
            return false;
        }
        phase = free.isPresent() ? HackPhase.MENU : HackPhase.CHOOSING;
        if (free.isPresent()) {
            target().connect();
        }
        enterDown = game.input().isHeld(GameAction.CONFIRM);
        game.events().playSound(SoundId.BEEP);
        return true;
    }

    /** @return the robot the phone could get into now: the nearest one in reach that has not noticed the player */
    public Optional<Entity> inReach() {
        if (isActive() || lockFrames > 0 || !hasPhone()) {
            return Optional.empty();
        }
        return nearest(robotsNear().filter(near -> !((Hackable) near).isOnGuard()));
    }

    private Optional<Entity> underControl() {
        return hasPhone() ? nearest(robots(Hackable::isUnderControl)) : Optional.empty();
    }

    private String whyNot() {
        if (!hasPhone()) {
            return GameText.HACK_NO_PHONE.text();
        }
        if (lockFrames > 0) {
            return GameText.HACK_LOCKED.formatted(Math.ceilDiv(lockFrames, FRAMES_PER_SECOND));
        }
        return robotsNear().findAny().isPresent() ? GameText.HACK_ON_GUARD.text() : GameText.HACK_NOTHING_NEAR.text();
    }

    private boolean hasPhone() {
        return game.player().inventory().items().stream().anyMatch(Phone.class::isInstance);
    }

    private Stream<Entity> robotsNear() {
        return robots(Hackable::canBeHacked).filter(monster -> tilesTo(monster) <= REACH_TILES);
    }

    private Stream<Entity> robots(Predicate<Hackable> which) {
        return Arrays.stream(game.world().monstersHere())
                .filter(monster -> monster instanceof Hackable machine && which.test(machine));
    }

    private Optional<Entity> nearest(Stream<Entity> monsters) {
        return monsters.min(Comparator.comparingDouble(this::tilesTo));
    }

    private double tilesTo(Entity monster) {
        return Math.hypot((double) monster.worldX() - game.player().worldX(),
                (double) monster.worldY() - game.player().worldY()) / game.dimensions().tileSize();
    }

    private Hackable target() {
        return (Hackable) robot;
    }

    /** The player puts the phone away. A robot that was not hacked yet does not notice; the others go on as they were. */
    public void cancel() {
        if (phase == HackPhase.MENU || phase == HackPhase.ALIGNING || phase == HackPhase.GUESSING) {
            target().disconnect(false);
        }
        end();
    }

    private void end() {
        phase = HackPhase.OFF;
        robot = null;
        signal = null;
        terminal = null;
        marker = null;
    }

    /** Forgets everything: a new game starts. */
    public void reset() {
        end();
        lockFrames = 0;
    }

    /** One frame passes, with the phone out or not. */
    public void tick() {
        lockFrames = Math.max(0, lockFrames - 1);
        enterDown = enterDown && game.input().isHeld(GameAction.CONFIRM);
        if (!isActive()) {
            return;
        }
        if (isLost()) {
            game.events().showMessage(GameText.HACK_LOST.text());
            end();
        } else if (phase == HackPhase.ALIGNING) {
            signal.tick();
        }
    }

    // It broke, or it is its own master again
    private boolean isLost() {
        boolean givingOrders = phase == HackPhase.CHOOSING || phase == HackPhase.PLACING;
        return !robot.isAlive() || robot.isDying() || givingOrders && !target().isUnderControl();
    }

    /**
     * Enter has been pressed. A key that is held is sent again and again by
     * the keyboard: only the first time counts.
     *
     * @return true if it counts
     */
    public boolean enterPressed() {
        boolean counts = !enterDown;
        enterDown = true;
        return counts;
    }

    // ------------------------------------------------------------------
    // Hacking
    // ------------------------------------------------------------------

    /** The player chooses to hack the robot: there comes its password or its signal. Only from the menu. */
    public void hack() {
        if (phase != HackPhase.MENU) {
            return;
        }
        if (signalNext) {
            signal = new SignalPuzzle(SIGNAL, FORGIVEN, random);
            phase = HackPhase.ALIGNING;
        } else {
            terminal = new PasswordTerminal(new PasswordPuzzle(GameText.PASSWORDS.lines(), WORDS, FORGIVEN, random), random);
            phase = HackPhase.GUESSING;
        }
        signalNext = !signalNext;
    }

    /**
     * The player tries a word as the password, or uses a hint. Only while guessing it.
     *
     * @param entry its place in the terminal
     */
    public void choose(int entry) {
        if (phase == HackPhase.GUESSING) {
            boolean hint = terminal.entries().get(entry).isHint() && !terminal.isUsed(entry);
            goOn(terminal.choose(entry), hint);
        }
    }

    /** The player stops the piece that is moving. Only while lining up the signal. */
    public void stopPiece() {
        if (phase != HackPhase.ALIGNING) {
            return;
        }
        int before = signal.aligned();
        PuzzleStatus status = signal.stop();
        goOn(status, signal.aligned() > before);
    }

    // The way in is open, closed for good, or still being tried
    private void goOn(PuzzleStatus status, boolean closer) {
        if (status == PuzzleStatus.FAILED) {
            raiseAlarm();
        } else if (status == PuzzleStatus.SOLVED) {
            game.events().playSound(SoundId.UNLOCK);
            game.events().showMessage(GameText.HACK_DONE.text());
            target().takeOver();
            phase = HackPhase.CHOOSING;
        } else {
            game.events().playSound(closer ? SoundId.CURSOR : SoundId.BLOCK);
        }
    }

    private void raiseAlarm() {
        lockFrames = LOCK_FRAMES;
        game.events().playSound(SoundId.ALARM);
        game.events().showMessage(GameText.HACK_FAILED.text());
        target().disconnect(true);
        end();
    }

    // ------------------------------------------------------------------
    // Giving orders
    // ------------------------------------------------------------------

    /**
     * The robot is told what to do; to send it somewhere, the place is chosen
     * next. A repair is paid with charges, and only for a damaged robot next
     * to the player: if not, a message says why and it goes on as it was.
     * Only while choosing.
     *
     * @param order not null
     */
    public void give(HackOrder order) {
        Objects.requireNonNull(order, "order");
        if (phase != HackPhase.CHOOSING) {
            return;
        }
        if (order == HackOrder.GO_TO) {
            marker = new PlaceMarker(game);
            phase = HackPhase.PLACING;
            return;
        }
        if (order == HackOrder.REPAIR && !payRepair()) {
            end();
            return;
        }
        Hackable hacked = target();
        end();
        hacked.obey(order);
    }

    private boolean payRepair() {
        Pouch pouch = game.player().pouch();
        String problem = null;
        if (!target().isDamaged()) {
            problem = GameText.REPAIR_NOT_NEEDED.text();
        } else if (tilesTo(robot) > REACH_TILES) {
            problem = GameText.REPAIR_TOO_FAR.text();
        } else if (pouch.count(Ammo.BATTERY) < REPAIR_CHARGES) {
            problem = GameText.REPAIR_NO_CHARGES.formatted(REPAIR_CHARGES);
        }
        if (problem != null) {
            game.events().playSound(SoundId.BLOCK);
            game.events().showMessage(problem);
            return false;
        }
        pouch.use(Ammo.BATTERY, REPAIR_CHARGES);
        return true;
    }

    /** The mark moves one tile. Only while choosing the place. */
    public void moveMark(Direction way) {
        if (phase == HackPhase.PLACING) {
            marker.move(Objects.requireNonNull(way, "way"));
        }
    }

    /** The mark goes to the tile under that point of the screen, in pixels. Only while choosing the place. */
    public void pointMark(int x, int y) {
        if (phase == HackPhase.PLACING) {
            marker.pointAt(x, y);
        }
    }

    /** The robot is sent where the mark is, if it can stand there. Only while choosing the place. */
    public void send() {
        if (phase != HackPhase.PLACING) {
            return;
        }
        if (!marker.isFree()) {
            game.events().playSound(SoundId.BLOCK);
            game.events().showMessage(GameText.HACK_NO_PLACE.text());
            return;
        }
        target().goTo(marker.place());
        end();
    }

    // ------------------------------------------------------------------
    // What the screen shows
    // ------------------------------------------------------------------

    /** @return what the phone is showing */
    public HackPhase phase() {
        return phase;
    }

    /** @return true while the phone is out */
    public boolean isActive() {
        return phase != HackPhase.OFF;
    }

    /** @return the signal to line up; empty if it is not being done */
    public Optional<SignalPuzzle> signal() {
        return phase == HackPhase.ALIGNING ? Optional.of(signal) : Optional.empty();
    }

    /** @return the screen of the robot with the possible passwords; empty if it is not being guessed */
    public Optional<PasswordTerminal> terminal() {
        return phase == HackPhase.GUESSING ? Optional.of(terminal) : Optional.empty();
    }

    /** @return the tile the player is pointing at; empty if they are not choosing a place */
    public Optional<GridPoint> markedPlace() {
        return Optional.ofNullable(marker).map(PlaceMarker::place);
    }
}
