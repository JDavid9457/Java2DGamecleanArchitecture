package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.PointerEvent;
import domain.model.geometry.Box;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.item.MachineGun;
import domain.usecase.item.Pistol;
import domain.usecase.item.RedPotion;
import domain.usecase.item.Silencer;
import domain.usecase.item.WeaponKit;
import domain.usecase.item.WeaponStat;

/** The inventory: how it is closed, what is left on the floor, and the way to the workshop. */
class CharacterInputTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final MenuDesk desk = new MenuDesk(game.ui(), game.audio());
    private final CharacterInput input = new CharacterInput(desk, player, game.events());
    private final WorkshopInput workshop = new WorkshopInput(desk, game.workshop());
    private final Pistol pistol = new Pistol(game.events());

    @BeforeEach
    void aBagWithAPistolAndThreePotions() {
        player.inventory().clear();
        Arrays.fill(game.world().objectsHere(), null);
        player.inventory().add(pistol);
        RedPotion potions = new RedPotion(game.events());
        potions.setAmount(3);
        player.inventory().add(potions);
        game.ui().playerSlotCol = 0;
        game.ui().playerSlotRow = 0;
        game.ui().changeState(GameState.CHARACTER);
    }

    private Item onTheFloor() {
        return Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull).findFirst().orElse(null);
    }

    @ParameterizedTest
    @EnumSource(value = GameAction.class, names = { "MENU", "CHARACTER" })
    void escAndCCloseIt(GameAction key) {
        input.handle(key);

        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void theWeaponInHandIsPutAwayAndLeftOnTheFloor() {
        player.equip(pistol);

        input.handle(GameAction.THROW);

        assertSame(pistol, onTheFloor());
        assertFalse(player.weapon().canFight());
        assertFalse(player.inventory().items().contains(pistol));
    }

    @Test
    void oneOfAStackIsLeftAtATime() {
        input.handle(GameAction.RIGHT);

        input.handle(GameAction.THROW);

        assertEquals(2, player.inventory().get(1).amount());
        assertEquals(1, onTheFloor().amount());
        assertEquals(ItemId.RED_POTION, onTheFloor().id());
    }

    @Test
    void anEmptySlotLeavesNothing() {
        input.handle(GameAction.DOWN);

        input.handle(GameAction.THROW);

        assertNull(onTheFloor());
    }

    @Test
    void xOpensTheWorkshopOnTheSelectedWeaponAndEscComesBack() {
        MachineGun other = new MachineGun(game.events());
        player.inventory().add(other);
        player.equip(pistol);
        input.handle(GameAction.RIGHT);
        input.handle(GameAction.RIGHT);

        input.handle(GameAction.CHANGE_ROUNDS);
        assertEquals(GameState.WORKSHOP, game.ui().state());
        assertSame(other, game.workshop().weapon().orElseThrow());

        workshop.handle(GameAction.RIGHT);
        assertSame(pistol, game.workshop().weapon().orElseThrow());
        workshop.handle(GameAction.MENU);
        assertEquals(GameState.CHARACTER, game.ui().state());
    }

    @Test
    void enterImprovesTheRowUnderTheCursor() {
        player.inventory().add(new WeaponKit(game.events()));
        input.handle(GameAction.CHANGE_ROUNDS);

        workshop.handle(GameAction.DOWN);
        workshop.handle(GameAction.CONFIRM);

        assertEquals(1, pistol.tuning().level(WeaponStat.POWER));
    }

    @Test
    void aKitOrASilencerOpensItAndIsNotSpent() {
        for (Item tool : List.of(new WeaponKit(game.events()), new Silencer(game.events()))) {
            game.ui().changeState(GameState.CHARACTER);

            tool.useFromInventory(player);

            assertEquals(GameState.WORKSHOP, game.ui().state());
            assertEquals(1, tool.amount());
        }
    }

    @Test
    void withNoWeaponTheWorkshopStaysShut() {
        player.inventory().clear();
        player.belongings().disarm();

        input.handle(GameAction.CHANGE_ROUNDS);

        assertEquals(GameState.CHARACTER, game.ui().state());
    }

    @Test
    void theFirstClickSelectsAndTheSecondUses() {
        game.ui().addOptionArea(1, new Box(100, 100, TILE, TILE));
        player.life().drain(2);
        int hurt = player.life().current();
        PointerEvent click = new PointerEvent(PointerEvent.Type.CLICK, 110, 110);

        input.handlePointer(click);
        assertEquals(1, game.ui().playerSlotCol);
        assertEquals(hurt, player.life().current());

        input.handlePointer(click);
        assertTrue(player.life().current() > hurt);
    }

    @Test
    void improvedAndPlainWeaponsDoNotShareASlot() {
        pistol.tuning().setLevel(WeaponStat.DAMAGE, 2);

        new Pistol(game.events()).pickUp(player);

        assertEquals(1, pistol.amount());
        assertEquals(3, player.inventory().size());
    }
}
