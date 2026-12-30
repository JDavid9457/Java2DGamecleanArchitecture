package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.input.DialogueInput;
import domain.usecase.input.MenuDesk;
import domain.usecase.input.TradeInput;
import domain.usecase.input.UiState;
import domain.usecase.item.MachineGun;
import domain.usecase.item.Pistol;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.rules.StandardTradeRules;
import domain.usecase.text.GameText;
import domain.usecase.trade.TradeUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Near somebody, Enter talks to them: the weapon in hand never goes off. */
class ConversationTest {

    private static final int TILE = 48;
    private static final int BULLETS = 10;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final UiState ui = new UiState();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            ui, events);
    private final Player player = game.player();
    private final Merchant merchant = new Merchant(game);

    @BeforeEach
    void aPistolAndNobodyElseAround() {
        Arrays.fill(game.world().npcsHere(), null);
        Arrays.fill(game.world().monstersHere(), null);
        game.world().npcsHere()[0] = merchant;
        player.moveTo(50 * TILE, 50 * TILE);
        player.face(Direction.RIGHT);
        player.equip(new Pistol(game.events()));
        player.pouch().add(Ammo.BULLET, BULLETS);
    }

    private void pressEnter() {
        input.held.add(GameAction.CONFIRM);
        player.pressEnter();
        player.update();
    }

    private int bullets() {
        return player.pouch().count(Ammo.BULLET);
    }

    // Pixels from the player's place to theirs: in front, a step away, and beside or behind
    @ParameterizedTest
    @CsvSource({ "50, 0", "70, 0", "0, 50", "0, -55", "-50, 0" })
    void nearSomebodyEnterTalksAndDoesNotShoot(int dx, int dy) {
        merchant.moveTo(50 * TILE + dx, 50 * TILE + dy);

        pressEnter();

        assertEquals(BULLETS, bullets());
        assertEquals(1, events.dialogues.size());
        assertEquals(merchant, ui.merchant);
    }

    @ParameterizedTest
    @CsvSource({ "144, 0", "0, 100", "-100, 0" })
    void farFromEverybodyItShoots(int dx, int dy) {
        merchant.moveTo(50 * TILE + dx, 50 * TILE + dy);

        pressEnter();

        assertEquals(BULLETS - 1, bullets());
        assertTrue(events.dialogues.isEmpty());
    }

    @Test
    void theMachineGunWaitsUntilEnterIsLetGo() {
        player.equip(new MachineGun(game.events()));
        merchant.moveTo(50 * TILE + 50, 50 * TILE);
        pressEnter();
        merchant.moveTo(10 * TILE, 10 * TILE);
        for (int frame = 0; frame < 30; frame++) {
            player.update();
        }
        assertEquals(BULLETS, bullets());

        input.held.clear();
        player.update();
        pressEnter();

        assertEquals(BULLETS - 1, bullets());
    }

    @Test
    void leavingTheShopGoesBackToTheGameWithNoBoxToClose() {
        for (GameAction key : new GameAction[] { GameAction.MENU, GameAction.CONFIRM }) {
            game.openTradeWith(merchant);
            ui.changeState(GameState.TRADE);
            ui.selectedOption = TradeInput.LEAVE_OPTION;

            new TradeInput(new MenuDesk(ui, game.audio()), player, new TradeUseCase(new StandardTradeRules()), events)
                    .handle(key);

            assertEquals(GameState.PLAY, ui.state());
            assertEquals(GameText.COME_AGAIN.text(), merchant.speech().line().orElseThrow());
            assertTrue(events.dialogues.isEmpty());
        }
    }

    @Test
    void escapeClosesADialogueToo() {
        ui.openDialogue("Hello, lad.", 0);

        new DialogueInput(new MenuDesk(ui, game.audio())).handle(GameAction.MENU);

        assertEquals(GameState.PLAY, ui.state());
    }
}
