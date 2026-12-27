package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** The kits improve the weapon in hand, for good and up to a limit. */
class WeaponKitTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();
    private final WeaponKit kit = new WeaponKit(game.events());

    @BeforeEach
    void someKits() {
        kit.setAmount(5);
        player.inventory().add(kit);
    }

    private void use(int times) {
        for (int i = 0; i < times; i++) {
            kit.useFromInventory(player);
        }
    }

    @Test
    void theWeaponInHandGetsStronger() {
        int before = player.attack();

        use(1);

        assertTrue(player.attack() > before);
        assertEquals("+1", player.weapon().mark());
        assertEquals(4, kit.amount());
    }

    @Test
    void theOtherWeaponsStayTheSame() {
        use(1);

        player.equip(new Pistol(game.events()));

        assertEquals("", player.weapon().mark());
    }

    @Test
    void atItsBestTheKitIsNotWasted() {
        use(Weapon.MOST_UPGRADES + 1);

        assertEquals(Weapon.MOST_UPGRADES, player.weapon().upgrades());
        assertFalse(player.weapon().canImprove());
        assertEquals(5 - Weapon.MOST_UPGRADES, kit.amount());
    }

    @Test
    void anImprovedWeaponIsWorthMore() {
        int before = player.weapon().price();

        use(1);

        assertTrue(player.weapon().price() > before);
    }
}
