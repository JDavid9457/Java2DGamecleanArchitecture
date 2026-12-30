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
import domain.model.item.WeaponStat;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.item.SilencerUseCase;
import domain.usecase.item.WeaponKitUseCase;

/** The inventory: how it is closed, what is left on the floor, and the way to the workshop. */
class CharacterInputUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final MenuDeskUseCase desk = new MenuDeskUseCase(game.ui(), game.audio());
    private final CharacterInputUseCase input = new CharacterInputUseCase(desk, playerUseCase, game.events());
    private final WorkshopInputUseCase workshop = new WorkshopInputUseCase(desk, game.workshop());
    private final PistolUseCase pistolUseCase = new PistolUseCase(game.events());

    @BeforeEach
    void aBagWithAPistolAndThreePotions() {
        playerUseCase.inventory().clear();
        Arrays.fill(game.world().objectsHere(), null);
        playerUseCase.inventory().add(pistolUseCase);
        RedPotionUseCase potions = new RedPotionUseCase(game.events());
        potions.setAmount(3);
        playerUseCase.inventory().add(potions);
        game.ui().playerSlotCol = 0;
        game.ui().playerSlotRow = 0;
        game.ui().changeState(GameState.CHARACTER);
    }

    private ItemUseCase onTheFloor() {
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
        playerUseCase.equip(pistolUseCase);

        input.handle(GameAction.THROW);

        assertSame(pistolUseCase, onTheFloor());
        assertFalse(playerUseCase.weapon().canFight());
        assertFalse(playerUseCase.inventory().items().contains(pistolUseCase));
    }

    @Test
    void oneOfAStackIsLeftAtATime() {
        input.handle(GameAction.RIGHT);

        input.handle(GameAction.THROW);

        assertEquals(2, playerUseCase.inventory().get(1).amount());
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
        MachineGunUseCase other = new MachineGunUseCase(game.events());
        playerUseCase.inventory().add(other);
        playerUseCase.equip(pistolUseCase);
        input.handle(GameAction.RIGHT);
        input.handle(GameAction.RIGHT);

        input.handle(GameAction.CHANGE_ROUNDS);
        assertEquals(GameState.WORKSHOP, game.ui().state());
        assertSame(other, game.workshop().weapon().orElseThrow());

        workshop.handle(GameAction.RIGHT);
        assertSame(pistolUseCase, game.workshop().weapon().orElseThrow());
        workshop.handle(GameAction.MENU);
        assertEquals(GameState.CHARACTER, game.ui().state());
    }

    @Test
    void enterImprovesTheRowUnderTheCursor() {
        playerUseCase.inventory().add(new WeaponKitUseCase(game.events()));
        input.handle(GameAction.CHANGE_ROUNDS);

        workshop.handle(GameAction.DOWN);
        workshop.handle(GameAction.CONFIRM);

        assertEquals(1, pistolUseCase.tuning().level(WeaponStat.POWER));
    }

    @Test
    void aKitOrASilencerOpensItAndIsNotSpent() {
        for (ItemUseCase tool : List.of(new WeaponKitUseCase(game.events()), new SilencerUseCase(game.events()))) {
            game.ui().changeState(GameState.CHARACTER);

            tool.useFromInventory(playerUseCase);

            assertEquals(GameState.WORKSHOP, game.ui().state());
            assertEquals(1, tool.amount());
        }
    }

    @Test
    void withNoWeaponTheWorkshopStaysShut() {
        playerUseCase.inventory().clear();
        playerUseCase.belongings().disarm();

        input.handle(GameAction.CHANGE_ROUNDS);

        assertEquals(GameState.CHARACTER, game.ui().state());
    }

    @Test
    void theFirstClickSelectsAndTheSecondUses() {
        game.ui().addOptionArea(1, new Box(100, 100, TILE, TILE));
        playerUseCase.life().drain(2);
        int hurt = playerUseCase.life().current();
        PointerEvent click = new PointerEvent(PointerEvent.Type.CLICK, 110, 110);

        input.handlePointer(click);
        assertEquals(1, game.ui().playerSlotCol);
        assertEquals(hurt, playerUseCase.life().current());

        input.handlePointer(click);
        assertTrue(playerUseCase.life().current() > hurt);
    }

    @Test
    void improvedAndPlainWeaponsDoNotShareASlot() {
        pistolUseCase.tuning().setLevel(WeaponStat.DAMAGE, 2);

        new PistolUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(1, pistolUseCase.amount());
        assertEquals(3, playerUseCase.inventory().size());
    }
}
