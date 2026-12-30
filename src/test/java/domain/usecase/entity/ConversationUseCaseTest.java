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
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.text.GameText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.input.DialogueInputUseCase;
import domain.usecase.input.MenuDeskUseCase;
import domain.usecase.input.TradeInputUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.rules.StandardTradeRulesUseCase;
import domain.usecase.trade.TradeUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Near somebody, Enter talks to them: the weapon in hand never goes off. */
class ConversationUseCaseTest {

    private static final int TILE = 48;
    private static final int BULLETS = 10;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final UiStateUseCase ui = new UiStateUseCase();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            ui, events);
    private final PlayerUseCase playerUseCase = game.player();
    private final MerchantUseCase merchantUseCase = new MerchantUseCase(game);

    @BeforeEach
    void aPistolAndNobodyElseAround() {
        Arrays.fill(game.world().npcsHere(), null);
        Arrays.fill(game.world().monstersHere(), null);
        game.world().npcsHere()[0] = merchantUseCase;
        playerUseCase.moveTo(50 * TILE, 50 * TILE);
        playerUseCase.face(Direction.RIGHT);
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, BULLETS);
    }

    private void pressEnter() {
        input.held.add(GameAction.CONFIRM);
        playerUseCase.pressEnter();
        playerUseCase.update();
    }

    private int bullets() {
        return playerUseCase.pouch().count(Ammo.BULLET);
    }

    // Pixels from the player's place to theirs: in front, a step away, and beside or behind
    @ParameterizedTest
    @CsvSource({ "50, 0", "70, 0", "0, 50", "0, -55", "-50, 0" })
    void nearSomebodyEnterTalksAndDoesNotShoot(int dx, int dy) {
        merchantUseCase.moveTo(50 * TILE + dx, 50 * TILE + dy);

        pressEnter();

        assertEquals(BULLETS, bullets());
        assertEquals(1, events.dialogues.size());
        assertEquals(merchantUseCase, ui.merchant);
    }

    @ParameterizedTest
    @CsvSource({ "144, 0", "0, 100", "-100, 0" })
    void farFromEverybodyItShoots(int dx, int dy) {
        merchantUseCase.moveTo(50 * TILE + dx, 50 * TILE + dy);

        pressEnter();

        assertEquals(BULLETS - 1, bullets());
        assertTrue(events.dialogues.isEmpty());
    }

    @Test
    void theMachineGunWaitsUntilEnterIsLetGo() {
        playerUseCase.equip(new MachineGunUseCase(game.events()));
        merchantUseCase.moveTo(50 * TILE + 50, 50 * TILE);
        pressEnter();
        merchantUseCase.moveTo(10 * TILE, 10 * TILE);
        for (int frame = 0; frame < 30; frame++) {
            playerUseCase.update();
        }
        assertEquals(BULLETS, bullets());

        input.held.clear();
        playerUseCase.update();
        pressEnter();

        assertEquals(BULLETS - 1, bullets());
    }

    @Test
    void leavingTheShopGoesBackToTheGameWithNoBoxToClose() {
        for (GameAction key : new GameAction[] { GameAction.MENU, GameAction.CONFIRM }) {
            game.openTradeWith(merchantUseCase);
            ui.changeState(GameState.TRADE);
            ui.selectedOption = TradeInputUseCase.LEAVE_OPTION;

            new TradeInputUseCase(new MenuDeskUseCase(ui, game.audio()), playerUseCase,
                    new TradeUseCase(new StandardTradeRulesUseCase()), events)
                    .handle(key);

            assertEquals(GameState.PLAY, ui.state());
            assertEquals(GameText.COME_AGAIN.text(), merchantUseCase.speech().line().orElseThrow());
            assertTrue(events.dialogues.isEmpty());
        }
    }

    @Test
    void escapeClosesADialogueToo() {
        ui.openDialogue("Hello, lad.", 0);

        new DialogueInputUseCase(new MenuDeskUseCase(ui, game.audio())).handle(GameAction.MENU);

        assertEquals(GameState.PLAY, ui.state());
    }
}
