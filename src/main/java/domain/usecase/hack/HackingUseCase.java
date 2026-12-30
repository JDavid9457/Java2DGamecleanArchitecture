package domain.usecase.hack;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.model.character.Pouch;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.hack.CircuitPuzzle;
import domain.model.hack.CommandPuzzle;
import domain.model.hack.ExploitPuzzle;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPhase;
import domain.model.hack.HackTechnique;
import domain.model.hack.gateway.Hackable;
import domain.model.hack.PasswordPuzzle;
import domain.model.hack.PasswordTerminal;
import domain.model.hack.PulsePuzzle;
import domain.model.hack.PuzzleStatus;
import domain.model.hack.SignalPuzzle;
import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.PhoneUseCase;

/**
 * The phone: it gets into a robot the player has come up to without being
 * noticed, by guessing its password or lining up its signal (they take turns),
 * and then tells it what to do. Too many mistakes raise the alarm and lock the
 * phone for a while. The world does not stop meanwhile, except while guessing
 * the password or tuning the pulse: they cover it.
 */
public class HackingUseCase {

    /** How far the phone reaches, in tiles, to get into a robot; once in, it reaches the whole map. */
    public static final double REACH_TILES = 2.5;
    /** Frames each piece of the signal takes to go and come back: each line is faster. */
    public static final List<Integer> SIGNAL = List.of(170, 135, 105);
    /** The electronic pulse: five signals, the fifth mistake is the last one, and a minute for all of them. */
    public static final PulsePuzzle.Rules PULSE = new PulsePuzzle.Rules(5, 5, 60 * 60);
    private static final PulsePuzzle.Rules EASY_PULSE = new PulsePuzzle.Rules(PULSE.signals(),
            PULSE.mistakes() + 1, PULSE.frames());
    /** Commands required for the command sequence hack. */
    public static final int COMMAND_LENGTH = 6;
    /** Maximum rotations allowed in the 3x3 circuit hack. */
    public static final int CIRCUIT_MOVES = 18;
    /** Hidden vulnerabilities and firewalls in the 3x3 exploit hack. */
    public static final int EXPLOIT_WEAK = 3;
    public static final int EXPLOIT_TRAPS = 3;
    /** Words to choose from when guessing the password. */
    public static final int WORDS = 8;
    /** Charges of the laser gun that a repair takes. */
    public static final int REPAIR_CHARGES = 5;
    /** Mistakes that do not raise the alarm. */
    public static final int FORGIVEN = 2;
    /** Mistakes forgiven besides those when it gets in by the weak spot of the robot... */
    public static final int WEAK_SPOT_MISTAKES = 1;
    /** ...and turns of the circuits. */
    public static final int WEAK_SPOT_MOVES = 6;
    /** Frames the phone cannot hack after the alarm. */
    public static final int LOCK_FRAMES = 10 * 60;
    private static final int FRAMES_PER_SECOND = 60;

    private final PlayerSurroundings game;
    private final RandomGenerator random;
    private HackPhase phase = HackPhase.OFF;
    private EntityUseCase robot;
    private SignalPuzzle signal;
    private PasswordTerminal terminal;
    private PulsePuzzle pulse;
    private CommandPuzzle commands;
    private CircuitPuzzle circuits;
    private ExploitPuzzle exploit;
    // The ways in take turns, and the player can also pick one with LEFT/RIGHT in MENU
    private HackTechnique selectedTechnique = HackTechnique.PASSWORD;
    private PlaceMarkerUseCase marker;
    private int lockFrames;
    // Still down since they last counted: the keyboard repeats a held key, and that is not another press
    private final Set<GameAction> down = EnumSet.noneOf(GameAction.class);

    /**
     * @param game   the place where the player and the robots are, not null
     * @param random where the signals come from, not null
     */
    public HackingUseCase(PlayerSurroundings game, RandomGenerator random) {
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
        Optional<EntityUseCase> free = inReach();
        robot = free.or(this::underControl).orElse(null);
        if (robot == null) {
            game.events().showMessage(whyNot());
            return false;
        }
        phase = free.isPresent() ? HackPhase.MENU : HackPhase.CHOOSING;
        if (free.isPresent()) {
            target().weakSpot().ifPresent(way -> selectedTechnique = way);
            target().connect();
        }
        rememberHeldKeys();
        game.events().playSound(SoundId.BEEP);
        return true;
    }

    /** @return the robot the phone could get into now: the nearest one in reach that has not noticed the player */
    public Optional<EntityUseCase> inReach() {
        if (isActive() || lockFrames > 0 || !hasPhone()) {
            return Optional.empty();
        }
        return nearest(robotsNear().filter(near -> !((Hackable) near).isOnGuard()));
    }

    private Optional<EntityUseCase> underControl() {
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
        return game.player().inventory().items().stream().anyMatch(PhoneUseCase.class::isInstance);
    }

    private Stream<EntityUseCase> robotsNear() {
        return robots(Hackable::canBeHacked).filter(monster -> tilesTo(monster) <= REACH_TILES);
    }

    private Stream<EntityUseCase> robots(Predicate<Hackable> which) {
        return Arrays.stream(game.world().monstersHere())
                .filter(monster -> monster instanceof Hackable machine && which.test(machine));
    }

    private Optional<EntityUseCase> nearest(Stream<EntityUseCase> monsters) {
        return monsters.min(Comparator.comparingDouble(this::tilesTo));
    }

    private double tilesTo(EntityUseCase monster) {
        return Math.hypot((double) monster.worldX() - game.player().worldX(),
                (double) monster.worldY() - game.player().worldY()) / game.dimensions().tileSize();
    }

    private Hackable target() {
        return (Hackable) robot;
    }

    /**
     * The player puts the phone away. A robot that was not hacked yet does not notice; the others go on as they were.
     */
    public void cancel() {
        if (phase.isIntrusion()) {
            target().disconnect(false);
        }
        end();
    }

    private void end() {
        phase = HackPhase.OFF;
        robot = null;
        signal = null;
        terminal = null;
        pulse = null;
        commands = null;
        circuits = null;
        exploit = null;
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
        down.removeIf(key -> !game.input().isHeld(key));
        if (!isActive()) {
            return;
        }
        if (isLost()) {
            game.events().showMessage(GameText.HACK_LOST.text());
            end();
        } else if (phase == HackPhase.ALIGNING) {
            signal.tick();
        } else if (phase == HackPhase.PULSING) {
            pulse.tick();
            alarmIfLate();
        }
    }

    private void alarmIfLate() {
        if (pulse.status() == PuzzleStatus.FAILED) {
            raiseAlarm();
        }
    }

    // It broke, or it is its own master again
    private boolean isLost() {
        boolean givingOrders = phase == HackPhase.CHOOSING || phase == HackPhase.PLACING;
        return !robot.isAlive() || robot.isDying() || givingOrders && !target().isUnderControl();
    }

    // Whatever was already down is not meant for what comes next
    private void rememberHeldKeys() {
        Arrays.stream(GameAction.values()).filter(game.input()::isHeld).forEach(down::add);
    }

    /**
     * A key has been pressed. One that is held is sent again and again by the
     * keyboard: only the first time counts.
     *
     * @param key which one, not null
     * @return true if it counts
     */
    public boolean isNewPress(GameAction key) {
        return down.add(Objects.requireNonNull(key, "key"));
    }

    // ------------------------------------------------------------------
    // Hacking
    // ------------------------------------------------------------------

    /** Changes the hacking technique selected in the phone menu. */
    public void cycleTechnique(int step) {
        if (phase != HackPhase.MENU) {
            return;
        }
        selectedTechnique = step < 0 ? selectedTechnique.previous() : selectedTechnique.next();
    }

    /** @return the technique that {@link #hack()} will launch next */
    public HackTechnique selectedTechnique() {
        return selectedTechnique;
    }

    /** The player chooses to hack the robot with the currently selected technique. Only from the menu. */
    public void hack() {
        hack(selectedTechnique);
    }

    /** Starts hacking the robot with the given technique. Only from the menu. */
    public void hack(HackTechnique technique) {
        Objects.requireNonNull(technique, "technique");
        if (phase != HackPhase.MENU) {
            return;
        }
        boolean easier = target().weakSpot().filter(technique::equals).isPresent();
        int forgiven = FORGIVEN + (easier ? WEAK_SPOT_MISTAKES : 0);
        switch (technique) {
            case PASSWORD -> terminal = new PasswordTerminal(
                    new PasswordPuzzle(GameText.PASSWORDS.lines(), WORDS, forgiven, random), random);
            case SIGNAL -> signal = new SignalPuzzle(SIGNAL, forgiven, random);
            case PULSE -> pulse = new PulsePuzzle(easier ? EASY_PULSE : PULSE, random);
            case COMMANDS -> commands = new CommandPuzzle(COMMAND_LENGTH, forgiven, random);
            case CIRCUITS -> circuits = new CircuitPuzzle(CIRCUIT_MOVES + (easier ? WEAK_SPOT_MOVES : 0), random);
            case EXPLOIT -> exploit = new ExploitPuzzle(EXPLOIT_WEAK, EXPLOIT_TRAPS, forgiven, random);
        }
        phase = HackPhase.of(technique);
        rememberHeldKeys();
        selectedTechnique = technique.next();
    }

    /** The player says their signal is like the target. Only while in {@link HackPhase#PULSING}. */
    public void lockPulse() {
        if (phase != HackPhase.PULSING) {
            return;
        }
        int before = pulse.locked();
        PuzzleStatus status = pulse.lock();
        goOn(status, pulse.locked() > before);
    }

    /** Enters a directional command. Only while in {@link HackPhase#SCRIPTING}. */
    public void enterCommand(Direction command) {
        if (phase != HackPhase.SCRIPTING) {
            return;
        }
        int before = commands.entered();
        PuzzleStatus status = commands.enter(Objects.requireNonNull(command, "command"));
        goOn(status, commands.entered() > before);
    }

    /** Rotates a wire piece 90 degrees clockwise. Only while in {@link HackPhase#WIRING}. */
    public void rotateCircuit(int col, int row) {
        if (phase != HackPhase.WIRING) {
            return;
        }
        PuzzleStatus status = circuits.rotate(col, row);
        goOn(status, circuits.isPowered(col, row));
    }

    /** Probes a node in the vulnerability grid. Only while in {@link HackPhase#EXPLOITING}. */
    public void probeExploit(int col, int row) {
        if (phase != HackPhase.EXPLOITING || exploit.isRevealed(col, row)) {
            return;
        }
        int before = exploit.found();
        int mistakesBefore = exploit.mistakesLeft();
        PuzzleStatus status = exploit.probe(col, row);
        goOn(status, exploit.found() > before || exploit.mistakesLeft() == mistakesBefore);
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
            marker = new PlaceMarkerUseCase(game);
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

    /** @return the robot the phone is in, or getting into; empty while it is put away */
    public Optional<EntityUseCase> robot() {
        return Optional.ofNullable(robot);
    }

    /** @return the way in that forgives more with that robot; empty if there is none, or no robot */
    public Optional<HackTechnique> weakSpot() {
        return robot().flatMap(found -> ((Hackable) found).weakSpot());
    }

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

    /** @return the signals to tune; empty if not pulsing */
    public Optional<PulsePuzzle> pulse() {
        return phase == HackPhase.PULSING ? Optional.of(pulse) : Optional.empty();
    }

    /** @return the command sequence puzzle; empty if not scripting */
    public Optional<CommandPuzzle> commands() {
        return phase == HackPhase.SCRIPTING ? Optional.of(commands) : Optional.empty();
    }

    /** @return the circuit rotation puzzle; empty if not wiring */
    public Optional<CircuitPuzzle> circuits() {
        return phase == HackPhase.WIRING ? Optional.of(circuits) : Optional.empty();
    }

    /** @return the vulnerability probe puzzle; empty if not exploiting */
    public Optional<ExploitPuzzle> exploit() {
        return phase == HackPhase.EXPLOITING ? Optional.of(exploit) : Optional.empty();
    }

    /** @return the tile the player is pointing at; empty if they are not choosing a place */
    public Optional<GridPoint> markedPlace() {
        return Optional.ofNullable(marker).map(PlaceMarkerUseCase::place);
    }
}
