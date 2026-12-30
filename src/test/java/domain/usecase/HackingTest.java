package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPhase;
import domain.model.hack.PasswordTerminal;
import domain.model.hack.PulsePuzzle;
import domain.model.hack.PulseWave.Dial;
import domain.model.hack.SignalPuzzle;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Player;
import domain.usecase.hack.Hacking;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.MenuArea;
import domain.usecase.input.PulseInput;
import domain.usecase.input.UiState;
import domain.usecase.item.Phone;
import domain.usecase.monster.AttackBrain;
import domain.usecase.monster.GuardBrain;
import domain.usecase.monster.RepairBrain;
import domain.usecase.monster.Robot;
import domain.usecase.monster.RobotKind;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.text.GameText;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The phone (key H): the signal to line up, the orders for the robot, and what a mistake costs. */
class HackingTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final FakePorts.Audio audio = new FakePorts.Audio();
    private final UiState ui = new UiState();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(audio, FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            ui, events);
    private final InputDispatcher dispatcher = new InputDispatcher(game);
    private final Player player = game.player();
    private final Robot robot = new Robot(game);

    @BeforeEach
    void aRobotThatHasNotSeenThePlayer() {
        ui.changeState(GameState.PLAY);
        player.inventory().add(new Phone(events));
        robot.moveTo(player.worldX() + 2 * TILE, player.worldY());
        robot.face(Direction.RIGHT);
        game.world().monstersHere()[0] = robot;
        // The two ways in take turns: put the password away, and the next one is the signal
        game.hacking().start();
        game.hacking().hack();
        game.hacking().cancel();
        events.sounds.clear();
    }

    private void beginGuessing() {
        tap(GameAction.HACK);
        while (game.hacking().selectedTechnique() != domain.model.hack.HackTechnique.PASSWORD) {
            tap(GameAction.RIGHT);
        }
        tap(GameAction.CONFIRM);
    }

    private PasswordTerminal terminal() {
        return game.hacking().terminal().orElseThrow();
    }

    private int word(boolean right) {
        return IntStream.range(0, terminal().entries().size())
                .filter(i -> !terminal().isUsed(i) && !terminal().entries().get(i).isHint())
                .filter(i -> right == (terminal().puzzle().matches(terminal().entries().get(i).word()) == 5))
                .findFirst().orElseThrow();
    }

    private void choose(int entry) {
        while (ui.selectedOption != entry) {
            tap(GameAction.DOWN);
        }
        tap(GameAction.CONFIRM);
    }

    private void tryWord(boolean right) {
        choose(word(right));
    }

    @Test
    void thePasswordAlsoOpensTheRobot() {
        beginGuessing();
        assertEquals(HackPhase.GUESSING, game.hacking().phase());

        tryWord(false);
        tryWord(true);

        assertEquals(HackPhase.CHOOSING, game.hacking().phase());
        assertEquals(0, ui.selectedOption);
        assertTrue(robot.isUnderControl());
    }

    @Test
    void threeWrongWordsRaiseTheAlarm() {
        beginGuessing();

        tryWord(false);
        tryWord(false);
        tryWord(false);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.isOnGuard());
    }

    @Test
    void aHintCostsNoMistake() {
        beginGuessing();
        int hint = IntStream.range(0, terminal().entries().size())
                .filter(i -> terminal().entries().get(i).isHint()).findFirst().orElseThrow();

        choose(hint);

        assertEquals(HackPhase.GUESSING, game.hacking().phase());
        assertEquals(Hacking.FORGIVEN, terminal().puzzle().mistakesLeft());
        assertEquals(1, terminal().chosen().size());
    }

    // The terminal covers the game: nobody can be hurt behind it
    @Test
    void theWorldWaitsWhileTheTerminalIsOpen() {
        beginGuessing();
        long before = game.playTime().seconds();

        frames(120);

        assertEquals(before, game.playTime().seconds());
    }

    @Test
    void rightChangesTheColumnOfWordsAndComesBack() {
        beginGuessing();

        tap(GameAction.RIGHT);
        assertEquals(terminal().entries().size() / 2, ui.selectedOption);

        tap(GameAction.RIGHT);
        assertEquals(0, ui.selectedOption);
    }

    private void frame() {
        dispatcher.processPendingInput();
        if (ui.worldRuns()) {
            game.updateWorld();
        }
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            frame();
        }
    }

    // Down for a frame, then up for another
    private void tap(GameAction key) {
        input.pressed.add(key);
        input.held.add(key);
        frame();
        input.held.remove(key);
        frame();
    }

    private SignalPuzzle signal() {
        return game.hacking().signal().orElseThrow();
    }

    private void stopPiece(boolean inTheMiddle) {
        for (int i = 0; i < 300 && signal().isCentered(signal().aligned()) != inTheMiddle; i++) {
            frame();
        }
        tap(GameAction.CONFIRM);
    }

    private void beginHacking() {
        tap(GameAction.HACK);
        tap(GameAction.CONFIRM);
    }

    private void hack() {
        beginHacking();
        for (int i = 0; i < Hacking.SIGNAL.size(); i++) {
            stopPiece(true);
        }
    }

    private void choose(HackOrder order) {
        for (int i = 0; i < order.ordinal(); i++) {
            tap(GameAction.DOWN);
        }
        tap(GameAction.CONFIRM);
    }

    @Test
    void withoutAPhoneNothingHappens() {
        player.inventory().items().stream().filter(Phone.class::isInstance).toList()
                .forEach(phone -> player.inventory().remove(phone));

        tap(GameAction.HACK);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.messages.contains(GameText.HACK_NO_PHONE.text()));
    }

    @Test
    void theKeyIsOfferedOnlyWhenTheRobotCanBeHacked() {
        assertEquals(robot, game.robotToHack().orElseThrow());

        robot.brain().hurt(robot);
        assertTrue(game.robotToHack().isEmpty());
    }

    @Test
    void aRobotOutOfReachIsNotFound() {
        robot.moveTo(player.worldX() + 4 * TILE, player.worldY());

        tap(GameAction.HACK);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.messages.contains(GameText.HACK_NOTHING_NEAR.text()));
    }

    @Test
    void aRobotAfterThePlayerDoesNotLetThePhoneInUnlessKnockedOut() {
        robot.brain().hurt(robot);
        tap(GameAction.HACK);
        assertTrue(events.messages.contains(GameText.HACK_ON_GUARD.text()));

        robot.stun(300);
        tap(GameAction.HACK);

        assertEquals(GameState.HACKING, ui.state());
    }

    @Test
    void whileHackingThePlayerStandsStillAndTheWorldGoesOn() {
        beginHacking();
        int x = player.worldX();
        long before = game.playTime().seconds();

        input.held.add(GameAction.RIGHT);
        frames(60);

        assertEquals(HackPhase.ALIGNING, game.hacking().phase());
        assertEquals(x, player.worldX());
        assertEquals(before + 1, game.playTime().seconds());
    }

    @Test
    void liningUpTheSignalPutsTheRobotOnThePlayersSide() {
        hack();

        assertEquals(HackPhase.CHOOSING, game.hacking().phase());
        assertTrue(robot.isUnderControl());
        assertTrue(events.sounds.contains(SoundId.UNLOCK));
    }

    // The keyboard sends a held key again and again: it counts once
    @Test
    void aHeldEnterCountsOnce() {
        tap(GameAction.HACK);
        input.held.add(GameAction.CONFIRM);

        for (int i = 0; i < 40; i++) {
            input.pressed.add(GameAction.CONFIRM);
            frame();
        }

        assertEquals(HackPhase.ALIGNING, game.hacking().phase());
        assertEquals(Hacking.FORGIVEN, signal().mistakesLeft());
        assertEquals(0, signal().aligned());
    }

    @Test
    void twoMistakesAreForgivenAndTheThirdRaisesTheAlarmAndLocksThePhone() {
        beginHacking();
        stopPiece(false);
        stopPiece(false);
        assertEquals(0, signal().mistakesLeft());
        assertEquals(HackPhase.ALIGNING, game.hacking().phase());

        stopPiece(false);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.sounds.contains(SoundId.ALARM));
        assertTrue(robot.isOnGuard());
        robot.stun(1000);
        tap(GameAction.HACK);
        assertEquals(GameState.PLAY, ui.state());

        frames(Hacking.LOCK_FRAMES);
        robot.moveTo(player.worldX() + 2 * TILE, player.worldY());
        robot.stun(1000);
        tap(GameAction.HACK);
        assertEquals(GameState.HACKING, ui.state());
    }

    @Test
    void puttingThePhoneAwayDoesNotAlarmTheRobot() {
        tap(GameAction.HACK);
        tap(GameAction.DOWN);
        tap(GameAction.CONFIRM);

        assertEquals(GameState.PLAY, ui.state());
        assertFalse(robot.isOnGuard());
        assertTrue(robot.canBeHacked());

        beginHacking();
        tap(GameAction.MENU);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.canBeHacked());
    }

    @Test
    void withoutAnOrderItProtectsThePlayer() {
        hack();

        tap(GameAction.MENU);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.isUnderControl());
        assertTrue(robot.brain() instanceof GuardBrain);
    }

    @Test
    void theOrderCanBeChangedLaterFromAfar() {
        hack();
        choose(HackOrder.PROTECT);
        robot.moveTo(player.worldX() + 7 * TILE, player.worldY());

        tap(GameAction.HACK);
        assertEquals(HackPhase.CHOOSING, game.hacking().phase());
        choose(HackOrder.ATTACK);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.brain() instanceof AttackBrain);
    }

    @Test
    void itWalksToTheMarkedPlace() {
        hack();
        choose(HackOrder.GO_TO);
        for (int i = 0; i < 3; i++) {
            tap(GameAction.DOWN);
        }
        GridPoint place = game.markedPlace().orElseThrow();
        assertEquals(player.worldY() / TILE + 3, place.row());

        tap(GameAction.CONFIRM);
        assertTrue(game.markedPlace().isEmpty());
        assertEquals(GameState.PLAY, ui.state());
        frames(300);

        assertEquals(place, robot.senses().ownTile());
    }

    @Test
    void theMouseMarksAPlaceToo() {
        hack();
        choose(HackOrder.GO_TO);

        input.pointer.add(new PointerEvent(PointerEvent.Type.MOVE, player.screenX + TILE * 4 + 5, player.screenY + 5));
        frame();

        assertEquals(new GridPoint(player.worldX() / TILE + 4, player.worldY() / TILE), game.markedPlace().orElseThrow());
    }

    @Test
    void itCannotBeSentIntoAWallNorOffTheScreen() {
        int[][] layout = new int[120][120];
        layout[player.worldX() / TILE][player.worldY() / TILE - 1] = 1;
        game.tileMap().setSolid(1, true);
        game.tileMap().setLayout(game.world().currentMap(), layout);
        hack();
        choose(HackOrder.GO_TO);
        tap(GameAction.UP);

        tap(GameAction.CONFIRM);

        assertEquals(HackPhase.PLACING, game.hacking().phase());
        assertTrue(events.messages.contains(GameText.HACK_NO_PLACE.text()));
        for (int i = 0; i < 30; i++) {
            tap(GameAction.RIGHT);
        }
        assertTrue(game.markedPlace().orElseThrow().col() <= player.worldX() / TILE + 10);
    }

    private void hackedAndDamaged(int charges) {
        player.pouch().add(Ammo.BATTERY, charges);
        hack();
        robot.life().drain(6);
    }

    @Test
    void repairedItGetsItsLifeBackAndProtectsThePlayerAgain() {
        hackedAndDamaged(7);

        choose(HackOrder.REPAIR);
        assertEquals(2, player.pouch().count(Ammo.BATTERY));
        frames(30);
        assertTrue(robot.brain() instanceof RepairBrain);
        assertTrue(robot.isDamaged());

        frames(6 * RepairBrain.FRAMES_PER_POINT);

        assertFalse(robot.isDamaged());
        assertTrue(robot.brain() instanceof GuardBrain);
    }

    @Test
    void withoutEnoughChargesItIsNotRepaired() {
        hackedAndDamaged(Hacking.REPAIR_CHARGES - 1);

        choose(HackOrder.REPAIR);

        assertNotRepaired(GameText.REPAIR_NO_CHARGES.formatted(Hacking.REPAIR_CHARGES), Hacking.REPAIR_CHARGES - 1);
    }

    @Test
    void fromAfarItIsNotRepaired() {
        hackedAndDamaged(10);
        robot.moveTo(player.worldX() + 6 * TILE, player.worldY());

        choose(HackOrder.REPAIR);

        assertNotRepaired(GameText.REPAIR_TOO_FAR.text(), 10);
    }

    @Test
    void aWholeRobotIsNotRepairedAndCostsNothing() {
        player.pouch().add(Ammo.BATTERY, 10);
        hack();

        choose(HackOrder.REPAIR);

        assertNotRepaired(GameText.REPAIR_NOT_NEEDED.text(), 10);
    }

    // It goes on protecting the player, and nothing is paid
    private void assertNotRepaired(String why, int charges) {
        assertTrue(events.messages.contains(why));
        assertEquals(charges, player.pouch().count(Ammo.BATTERY));
        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.brain() instanceof GuardBrain);
    }

    @Test
    void shutDownItLeavesItsLootWithoutBlowingUp() {
        java.util.Arrays.fill(game.world().objectsHere(), null);
        hack();

        choose(HackOrder.SHUT_DOWN);
        closeTheLevelUp();
        frames(150);

        assertFalse(robot.isAlive());
        assertFalse(events.sounds.contains(SoundId.EXPLOSION));
        assertTrue(java.util.Arrays.stream(game.world().objectsHere()).anyMatch(java.util.Objects::nonNull));
    }

    private void closeTheLevelUp() {
        if (ui.state() == GameState.DIALOGUE) {
            tap(GameAction.CONFIRM);
        }
    }

    @Test
    void withNobodyNearItBlowsUpAfterThreeSeconds() {
        hack();
        choose(HackOrder.BLOW_UP);

        frames(170);
        assertTrue(robot.isAlive());
        assertFalse(events.sounds.contains(SoundId.EXPLOSION));

        frames(20);
        assertTrue(events.sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void ifTheRobotBreaksMeanwhileTheConnectionIsLost() {
        beginHacking();

        player.combat().defeat(robot);
        frame();

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.messages.contains(GameText.HACK_LOST.text()));
    }

    @Test
    void theTouchOfAConnectedRobotDoesNotHurt() {
        tap(GameAction.HACK);
        int life = player.life().current();

        player.combat().takeHit(robot);

        assertEquals(life, player.life().current());
    }

    private void putInstead(Robot model) {
        model.moveTo(robot.worldX(), robot.worldY());
        model.face(Direction.RIGHT);
        game.world().monstersHere()[0] = model;
    }

    @ParameterizedTest
    @EnumSource(RobotKind.class)
    void thePhoneBeginsByTheWeakSpotOfEachModel(RobotKind kind) {
        putInstead(kind.build(game));

        assertTrue(game.hacking().start());

        assertEquals(kind.weakSpot(), game.hacking().weakSpot());
        kind.weakSpot().ifPresent(way -> assertEquals(way, game.hacking().selectedTechnique()));
    }

    @Test
    void byItsWeakSpotADroneForgivesOneMoreMistake() {
        putInstead(RobotKind.DRONE.build(game));
        tap(GameAction.HACK);
        tap(GameAction.CONFIRM);

        for (int mistake = 1; mistake <= 3; mistake++) {
            stopPiece(false);
            assertTrue(game.hacking().isActive(), "mistake " + mistake);
        }
        stopPiece(false);

        assertFalse(game.hacking().isActive());
    }

    @Test
    void menuLeftAndRightCycleThroughAllSixTechniques() {
        tap(GameAction.HACK);
        assertEquals(domain.model.hack.HackTechnique.SIGNAL, game.hacking().selectedTechnique());

        tap(GameAction.RIGHT);
        assertEquals(domain.model.hack.HackTechnique.PULSE, game.hacking().selectedTechnique());

        tap(GameAction.LEFT);
        assertEquals(domain.model.hack.HackTechnique.SIGNAL, game.hacking().selectedTechnique());

        tap(GameAction.RIGHT);
        tap(GameAction.CONFIRM);
        assertEquals(HackPhase.PULSING, game.hacking().phase());
    }

    private PulsePuzzle pulse() {
        return game.hacking().pulse().orElseThrow();
    }

    private void beginPulse() {
        tap(GameAction.HACK);
        game.hacking().hack(domain.model.hack.HackTechnique.PULSE);
    }

    // With the keys, as a player does
    private void copyTheTarget() {
        for (Dial dial : Dial.values()) {
            while (ui.selectedOption != dial.ordinal()) {
                tap(GameAction.UP);
            }
            for (int i = 0; i < 100 && Math.abs(pulse().yours().at(dial) - pulse().target().at(dial)) > 1; i++) {
                tap(pulse().yours().at(dial) < pulse().target().at(dial) ? GameAction.RIGHT : GameAction.LEFT);
            }
        }
    }

    @Test
    void lockingTheFiveSignalsOpensTheRobot() {
        beginPulse();

        for (int i = 0; i < Hacking.PULSE.signals(); i++) {
            assertEquals(i, pulse().locked());
            copyTheTarget();
            tap(GameAction.CONFIRM);
        }

        assertEquals(HackPhase.CHOOSING, game.hacking().phase());
        assertEquals(0, ui.selectedOption);
        assertTrue(robot.isUnderControl());
    }

    @Test
    void theMomentTheSignalsAreAlikeIsHeardOnce() {
        beginPulse();
        audio.played.clear();

        copyTheTarget();

        assertTrue(pulse().isAlike());
        assertEquals(1, audio.played.stream().filter(sound -> sound == SoundId.BEEP).count());
    }

    @Test
    void tooManyWrongSignalsRaiseTheAlarm() {
        beginPulse();

        for (int i = 0; i < Hacking.PULSE.mistakes(); i++) {
            assertEquals(HackPhase.PULSING, game.hacking().phase());
            tap(GameAction.CONFIRM);
        }

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.isOnGuard());
    }

    @Test
    void theWorldWaitsForThePulseButItsClockDoesNot() {
        beginPulse();
        long before = game.playTime().seconds();

        frames(Hacking.PULSE.frames() - 1);
        assertEquals(HackPhase.PULSING, game.hacking().phase());
        assertEquals(before, game.playTime().seconds());

        frames(2);
        assertEquals(GameState.PLAY, ui.state());
        assertTrue(robot.isOnGuard());
    }

    @Test
    void theMouseDragsTheDialsAndPressesTheButton() {
        beginPulse();
        ui.addMenuArea(MenuArea.slider(Dial.AMPLITUDE.ordinal(), new Box(100, 50, 200, 20)));
        ui.addOptionArea(PulseInput.LOCK_ROW, new Box(100, 100, 50, 20));

        point(PointerEvent.Type.CLICK, 119, 60);
        assertEquals(10, pulse().yours().amplitude());
        point(PointerEvent.Type.DRAG, 500, 300);
        assertEquals(100, pulse().yours().amplitude());
        point(PointerEvent.Type.RELEASE, 500, 300);
        point(PointerEvent.Type.DRAG, 0, 60);
        assertEquals(100, pulse().yours().amplitude());

        pulse().tune(Dial.AMPLITUDE, pulse().target().amplitude());
        pulse().tune(Dial.FREQUENCY, pulse().target().frequency());
        point(PointerEvent.Type.CLICK, 120, 110);
        assertEquals(1, pulse().locked());
    }

    private void point(PointerEvent.Type type, int x, int y) {
        input.pointer.add(new PointerEvent(type, x, y));
        frame();
    }

    @Test
    void commandSequenceOpensTheRobot() {
        tap(GameAction.HACK);
        game.hacking().hack(domain.model.hack.HackTechnique.COMMANDS);
        assertEquals(HackPhase.SCRIPTING, game.hacking().phase());

        var sequence = game.hacking().commands().orElseThrow().sequence();
        for (Direction command : sequence) {
            GameAction key = switch (command) {
                case UP -> GameAction.UP;
                case DOWN -> GameAction.DOWN;
                case LEFT -> GameAction.LEFT;
                case RIGHT -> GameAction.RIGHT;
            };
            tap(key);
        }

        assertEquals(HackPhase.CHOOSING, game.hacking().phase());
        assertTrue(robot.isUnderControl());
    }

    // The keyboard sends a held key again and again
    @Test
    void aHeldKeyIsOnlyOneCommand() {
        tap(GameAction.HACK);
        input.held.add(GameAction.UP);
        game.hacking().hack(domain.model.hack.HackTechnique.COMMANDS);
        var commands = game.hacking().commands().orElseThrow();
        for (int i = 0; i < 10; i++) {
            input.pressed.add(GameAction.UP);
            frame();
        }
        assertEquals(0, commands.entered(), "it was down before");
        assertEquals(Hacking.FORGIVEN, commands.mistakesLeft());

        input.held.remove(GameAction.UP);
        frame();
        input.held.add(GameAction.UP);
        for (int i = 0; i < 10; i++) {
            input.pressed.add(GameAction.UP);
            frame();
        }
        assertEquals(1, commands.entered() + Hacking.FORGIVEN - commands.mistakesLeft());
    }

    @Test
    void circuitsAndExploitCanBeOpenedAndCancelledWithoutAlarm() {
        tap(GameAction.HACK);
        game.hacking().hack(domain.model.hack.HackTechnique.CIRCUITS);
        assertEquals(HackPhase.WIRING, game.hacking().phase());
        assertTrue(game.hacking().circuits().isPresent());
        tap(GameAction.MENU);
        assertFalse(robot.isOnGuard());

        tap(GameAction.HACK);
        game.hacking().hack(domain.model.hack.HackTechnique.EXPLOIT);
        assertEquals(HackPhase.EXPLOITING, game.hacking().phase());
        assertTrue(game.hacking().exploit().isPresent());
        tap(GameAction.MENU);
        assertFalse(robot.isOnGuard());
    }
}
