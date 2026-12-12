package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import org.junit.jupiter.api.Test;

class InventoryTest {

    private final Inventory<String> inventory = new Inventory<>(3);

    @Test
    void keepsTheOrderItemsWereAddedIn() {
        inventory.add("sword");
        inventory.add("key");
        assertEquals(List.of("sword", "key"), inventory.items());
        assertEquals("key", inventory.get(1));
        assertEquals(1, inventory.freeSlots());
    }

    @Test
    void cannotAddWhenFull() {
        inventory.add("a");
        inventory.add("b");
        inventory.add("c");
        assertTrue(inventory.isFull());
        BusinessException error = assertThrows(BusinessException.class, () -> inventory.add("d"));
        assertEquals(BusinessErrorMessage.INVENTORY_FULL, error.error());
        assertEquals(3, inventory.size());
    }

    @Test
    void removeMovesTheNextItemsUp() {
        inventory.add("a");
        inventory.add("b");
        inventory.add("c");
        assertEquals("b", inventory.remove(1));
        assertEquals(List.of("a", "c"), inventory.items());
    }

    @Test
    void removeByItemTakesOutThatVeryItem() {
        String first = new String("a");
        String second = new String("a");
        inventory.add(first);
        inventory.add(second);
        assertTrue(inventory.remove(second));
        assertSame(first, inventory.get(0));
        assertFalse(inventory.remove(second));
    }

    @Test
    void hasItemAtChecksTheIndex() {
        inventory.add("a");
        assertTrue(inventory.hasItemAt(0));
        assertFalse(inventory.hasItemAt(1));
        assertFalse(inventory.hasItemAt(-1));
    }

    @Test
    void theItemsCannotBeChangedFromOutside() {
        inventory.add("a");
        List<String> items = inventory.items();
        assertThrows(UnsupportedOperationException.class, () -> items.add("b"));
    }

    @Test
    void invalidUsesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Inventory<String>(0));
        assertThrows(NullPointerException.class, () -> inventory.add(null));
        assertThrows(IndexOutOfBoundsException.class, () -> inventory.remove(0));
    }
}
