package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.WeaponStats;
import domain.usecase.FakePorts;

import infrastructure.drivenadapters.render.SpriteRepository;

class ItemUseCaseTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    @Test
    void anItemWithNoUseSaysSo() {
        BusinessException error = assertThrows(BusinessException.class, () -> new KeyUseCase(EVENTS)
                .useFromInventory(null));
        assertEquals(BusinessErrorMessage.CANNOT_USE, error.error());
    }

    @Test
    void fixedItemsStayOnTheMap() {
        assertFalse(new DoorUseCase(EVENTS).pickUp(null));
        assertFalse(new ChestUseCase(EVENTS).pickUp(null));
    }

    @Test
    void onlyTheAxeCutsTrees() {
        assertTrue(new AxeUseCase(EVENTS).cutsTrees());
        assertFalse(new NormalSwordUseCase(EVENTS).cutsTrees());
    }

    @Test
    void aWeaponReachesAsFarAsItsStatsSay() {
        WeaponUseCase axe = new AxeUseCase(EVENTS);
        assertEquals(2, axe.attackValue());
        assertEquals(30, axe.attackArea().width());
        assertEquals(30, axe.attackArea().height());
        assertEquals(5, axe.knockBackPower());
    }

    static Stream<WeaponUseCase> weapons() {
        return Stream.of(new AxeUseCase(EVENTS), new NormalSwordUseCase(EVENTS));
    }

    // The player swings with images name_up_1 ... name_right_2, two tiles long
    @ParameterizedTest
    @MethodSource("weapons")
    void everyWeaponHasItsSwingImages(WeaponUseCase weaponUseCase) {
        SpriteRepository sprites = new SpriteRepository(48);
        for (String frame : List.of("_up_1", "_up_2", "_down_1", "_down_2")) {
            sprites.image(new Sprite(weaponUseCase.attackSprites() + frame, 1, 2));
        }
        for (String frame : List.of("_left_1", "_left_2", "_right_1", "_right_2")) {
            sprites.image(new Sprite(weaponUseCase.attackSprites() + frame, 2, 1));
        }
    }

    @Test
    void anItemNeedsSomewhereToReportWhatHappens() {
        assertThrows(NullPointerException.class, () -> new KeyUseCase(null));
    }

    @Test
    void invalidWeaponStatsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new WeaponStats(-1, 30, 0));
        assertThrows(IllegalArgumentException.class, () -> new WeaponStats(1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new WeaponStats(1, 30, -1));
    }
}
