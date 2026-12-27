package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.usecase.entity.Player;
import domain.usecase.hack.Hacking;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.UiState;
import domain.usecase.item.Phone;
import domain.usecase.monster.ExplodingDeath;
import domain.usecase.monster.Robot;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.text.GameText;

/** The phone (key H): the code in arrows, the orders for the robot, and what a mistake costs. */
class HackingTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final UiState ui = new UiState();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display())),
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

    private Direction nextArrow() {
        var puzzle = game.hacking().puzzle().orElseThrow();
        return puzzle.code().get(puzzle.entered());
    }

    private void solve() {
        tap(GameAction.HACK);
        for (int i = 0; i < Hacking.CODE_LENGTH; i++) {
            tap(GameAction.valueOf(nextArrow().name()));
        }
    }

    private void solveAndGive(HackOrder order) {
        solve();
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
        assertTrue(events.messages.contains(GameText.HACK_NO_PHONE));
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
        assertTrue(events.messages.contains(GameText.HACK_NOTHING_NEAR));
    }

    @Test
    void aRobotAfterThePlayerDoesNotLetThePhoneInUnlessKnockedOut() {
        robot.brain().hurt(robot);
        tap(GameAction.HACK);
        assertTrue(events.messages.contains(GameText.HACK_ON_GUARD));

        robot.stun(300);
        tap(GameAction.HACK);

        assertEquals(GameState.HACKING, ui.state());
    }

    @Test
    void whileHackingThePlayerStandsStillAndTheWorldGoesOn() {
        tap(GameAction.HACK);
        int x = player.worldX();
        int y = player.worldY();
        long before = game.playTime().seconds();
        frames(60);
        Direction next = nextArrow();

        tap(GameAction.valueOf(next.name()));

        assertEquals(x, player.worldX());
        assertEquals(y, player.worldY());
        assertEquals(before + 1, game.playTime().seconds());
        assertEquals(1, game.hacking().puzzle().orElseThrow().entered());
    }

    // The keyboard sends a held key again and again: it counts once
    @Test
    void aHeldKeyIsOneArrow() {
        tap(GameAction.HACK);
        GameAction key = GameAction.valueOf(nextArrow().name());
        input.held.add(key);

        for (int i = 0; i < 5; i++) {
            input.pressed.add(key);
            frame();
        }

        assertEquals(1, game.hacking().puzzle().orElseThrow().entered());
    }

    @Test
    void aWrongArrowRaisesTheAlarmAndLocksThePhone() {
        tap(GameAction.HACK);

        tap(GameAction.valueOf(nextArrow().opposite().name()));

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.sounds.contains(SoundId.ALARM));
        assertTrue(robot.isOnGuard());
        robot.stun(1000);
        tap(GameAction.HACK);
        assertEquals(GameState.PLAY, ui.state());

        frames(Hacking.LOCK_FRAMES);
        robot.stun(1000);
        tap(GameAction.HACK);
        assertEquals(GameState.HACKING, ui.state());
    }

    @Test
    void whenTheTimeIsUpItIsAMistake() {
        tap(GameAction.HACK);

        frames(Hacking.CODE_FRAMES);

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.messages.contains(GameText.HACK_FAILED));
    }

    @Test
    void puttingThePhoneAwayDoesNotAlarmTheRobot() {
        tap(GameAction.HACK);

        tap(GameAction.MENU);

        assertEquals(GameState.PLAY, ui.state());
        assertFalse(robot.isOnGuard());
        assertTrue(robot.canBeHacked());
    }

    @Test
    void shutDownItLeavesItsLootWithoutBlowingUp() {
        java.util.Arrays.fill(game.world().objectsHere(), null);
        int exp = player.progress().experience().exp();

        solveAndGive(HackOrder.SHUT_DOWN);
        frames(150);

        assertFalse(robot.isAlive());
        assertFalse(events.sounds.contains(SoundId.EXPLOSION));
        assertTrue(java.util.Arrays.stream(game.world().objectsHere()).anyMatch(java.util.Objects::nonNull));
        assertTrue(player.progress().experience().exp() > exp || player.progress().experience().level() > 1);
    }

    @Test
    void overloadedItBlowsUpAfterThreeSeconds() {
        solveAndGive(HackOrder.OVERLOAD);

        frames(170);
        assertTrue(robot.isAlive());
        assertFalse(events.sounds.contains(SoundId.EXPLOSION));

        frames(ExplodingDeath.FUSE_FRAMES / 4);
        assertTrue(events.sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void ifTheRobotBreaksMeanwhileTheConnectionIsLost() {
        tap(GameAction.HACK);

        player.combat().defeat(robot);
        frame();

        assertEquals(GameState.PLAY, ui.state());
        assertTrue(events.messages.contains(GameText.HACK_LOST));
    }

    @Test
    void theTouchOfAConnectedRobotDoesNotHurt() {
        tap(GameAction.HACK);
        int life = player.life().current();

        player.combat().takeHit(robot);

        assertEquals(life, player.life().current());
    }
}
