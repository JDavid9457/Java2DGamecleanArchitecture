package domain.usecase.entity;

import domain.model.gateways.GameEvents;
import domain.usecase.FakePorts;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.usecase.item.Axe;
import domain.usecase.item.BlueShield;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Weapon;
import domain.usecase.item.WoodShield;
import org.junit.jupiter.api.Test;

class EquipmentTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    private final Weapon sword = new NormalSword(EVENTS);
    private final WoodShield woodShield = new WoodShield(EVENTS);
    private final Equipment equipment = new Equipment(sword, woodShield);

    @Test
    void startsWithTheGivenItems() {
        assertSame(sword, equipment.weapon());
        assertSame(woodShield, equipment.shield());
    }

    @Test
    void aWeaponReplacesTheWeaponOnly() {
        Axe axe = new Axe(EVENTS);
        equipment.equip(axe);
        assertSame(axe, equipment.weapon());
        assertSame(woodShield, equipment.shield());
    }

    @Test
    void aShieldReplacesTheShieldOnly() {
        BlueShield blueShield = new BlueShield(EVENTS);
        equipment.equip(blueShield);
        assertSame(sword, equipment.weapon());
        assertSame(blueShield, equipment.shield());
    }

    @Test
    void knowsWhatIsInHand() {
        assertTrue(equipment.isEquipped(sword));
        assertTrue(equipment.isEquipped(woodShield));
        assertFalse(equipment.isEquipped(new NormalSword(EVENTS)));
        assertFalse(equipment.isEquipped(null));
    }

    @Test
    void nothingCanBeEquippedAsNull() {
        assertThrows(NullPointerException.class, () -> equipment.equip((Weapon) null));
        assertThrows(NullPointerException.class, () -> new Equipment(sword, null));
    }
}
