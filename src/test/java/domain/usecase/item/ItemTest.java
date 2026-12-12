package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.game.Sprite;
import domain.usecase.entity.EntityType;
import infrastructure.drivenadapters.render.SpriteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ItemTest {

    @Test
    void anItemWithNoUseSaysSo() {
        BusinessException error = assertThrows(BusinessException.class, () -> new Key(null).useFromInventory(null));
        assertEquals(BusinessErrorMessage.CANNOT_USE, error.error());
    }

    @Test
    void fixedItemsStayOnTheMap() {
        assertFalse(new Door(null).pickUp(null));
        assertFalse(new Chest(null).pickUp(null));
    }

    @Test
    void onlyTheAxeCutsTrees() {
        assertTrue(new Axe(null).cutsTrees());
        assertFalse(new NormalSword(null).cutsTrees());
    }

    @Test
    void aWeaponReachesAsFarAsItsStatsSay() {
        Weapon axe = new Axe(null);
        assertEquals(2, axe.attackValue());
        assertEquals(30, axe.attackArea.width());
        assertEquals(30, axe.attackArea.height());
        assertEquals(5, axe.knockBackPower);
    }

    static Stream<Weapon> weapons() {
        return Stream.of(new Axe(null), new NormalSword(null));
    }

    // The player swings with images name_up_1 ... name_right_2, two tiles long
    @ParameterizedTest
    @MethodSource("weapons")
    void everyWeaponHasItsSwingImages(Weapon weapon) {
        SpriteRepository sprites = new SpriteRepository(48);
        for (String frame : List.of("_up_1", "_up_2", "_down_1", "_down_2")) {
            sprites.image(new Sprite(weapon.attackSprites() + frame, 1, 2));
        }
        for (String frame : List.of("_left_1", "_left_2", "_right_1", "_right_2")) {
            sprites.image(new Sprite(weapon.attackSprites() + frame, 2, 1));
        }
    }

    @Test
    void everyItemIsOfTypeItem() {
        Stream.of(new Key(null), new Heart(null), new RedPotion(null), new WoodShield(null), new Axe(null))
                .forEach(item -> assertEquals(EntityType.ITEM, item.type));
    }

    @Test
    void invalidWeaponStatsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new WeaponStats(-1, 30, 0));
        assertThrows(IllegalArgumentException.class, () -> new WeaponStats(1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new WeaponStats(1, 30, -1));
    }
}
