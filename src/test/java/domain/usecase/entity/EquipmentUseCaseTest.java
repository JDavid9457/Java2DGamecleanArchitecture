package domain.usecase.entity;

import domain.model.game.gateway.GameEvents;
import domain.usecase.FakePorts;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.usecase.item.AxeUseCase;
import domain.usecase.item.BlueShieldUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.item.WoodShieldUseCase;
import org.junit.jupiter.api.Test;

class EquipmentUseCaseTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    private final WeaponUseCase sword = new NormalSwordUseCase(EVENTS);
    private final WoodShieldUseCase woodShieldUseCase = new WoodShieldUseCase(EVENTS);
    private final EquipmentUseCase equipmentUseCase = new EquipmentUseCase(sword, woodShieldUseCase);

    @Test
    void startsWithTheGivenItems() {
        assertSame(sword, equipmentUseCase.weapon());
        assertSame(woodShieldUseCase, equipmentUseCase.shield());
    }

    @Test
    void aWeaponReplacesTheWeaponOnly() {
        AxeUseCase axeUseCase = new AxeUseCase(EVENTS);
        equipmentUseCase.equip(axeUseCase);
        assertSame(axeUseCase, equipmentUseCase.weapon());
        assertSame(woodShieldUseCase, equipmentUseCase.shield());
    }

    @Test
    void aShieldReplacesTheShieldOnly() {
        BlueShieldUseCase blueShieldUseCase = new BlueShieldUseCase(EVENTS);
        equipmentUseCase.equip(blueShieldUseCase);
        assertSame(sword, equipmentUseCase.weapon());
        assertSame(blueShieldUseCase, equipmentUseCase.shield());
    }

    @Test
    void knowsWhatIsInHand() {
        assertTrue(equipmentUseCase.isEquipped(sword));
        assertTrue(equipmentUseCase.isEquipped(woodShieldUseCase));
        assertFalse(equipmentUseCase.isEquipped(new NormalSwordUseCase(EVENTS)));
        assertFalse(equipmentUseCase.isEquipped(null));
    }

    @Test
    void nothingCanBeEquippedAsNull() {
        assertThrows(NullPointerException.class, () -> equipmentUseCase.equip((WeaponUseCase) null));
        assertThrows(NullPointerException.class, () -> new EquipmentUseCase(sword, null));
    }
}
