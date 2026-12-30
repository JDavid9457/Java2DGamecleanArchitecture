package domain.usecase.item;

import java.util.Objects;
import java.util.Optional;

import domain.model.character.Inventory;
import domain.model.exceptions.BusinessException;

/**
 * Puts items into an inventory and takes them out, keeping alike items
 * (potions, pistols, axes...) together in one slot with a count, so the
 * inventory stays tidy.
 */
public final class ItemBag {

    /** The most items one slot holds. */
    public static final int MOST_IN_A_SLOT = 99;

    private ItemBag() {
    }

    /**
     * @param inventory where it would go, not null
     * @param item      what would go in, not null
     * @return true if it fits: on a stack of its kind or in a free slot
     */
    public static boolean hasRoomFor(Inventory<Item> inventory, Item item) {
        return stackFor(inventory, item).isPresent() || !inventory.isFull();
    }

    /**
     * Adds the item: onto a stack of its kind if there is one with room, else in a new slot.
     *
     * @throws NullPointerException if an argument is null
     * @throws BusinessException    INVENTORY_FULL if it does not fit; nothing changes then
     */
    public static void store(Inventory<Item> inventory, Item item) {
        Objects.requireNonNull(item, "item");
        Optional<Item> stack = stackFor(inventory, item);
        if (stack.isPresent()) {
            stack.get().setAmount(stack.get().amount() + item.amount());
        } else {
            inventory.add(item);
        }
    }

    /**
     * Takes one away: a stack gets one smaller, the last one leaves its slot.
     *
     * @param item one that is in the inventory, not null
     */
    public static void takeOne(Inventory<Item> inventory, Item item) {
        if (item.amount() > 1) {
            item.setAmount(item.amount() - 1);
        } else {
            inventory.remove(item);
        }
    }

    /**
     * Takes one out to do something else with it: the last one, or another just like those of its stack.
     *
     * @param inventory where it is, not null
     * @param item      one that is in the inventory, not null
     * @param catalog   makes the one that leaves a stack, not null
     * @return the one that is no longer in the inventory, never null
     */
    public static Item takeOut(Inventory<Item> inventory, Item item, ItemCatalog catalog) {
        Item taken = item.amount() > 1 ? catalog.anotherLike(item) : item;
        takeOne(inventory, item);
        return taken;
    }

    // A stack of the same kind with room for the newcomer
    private static Optional<Item> stackFor(Inventory<Item> inventory, Item item) {
        return inventory.items().stream()
                .filter(held -> held != item && held.isLike(item))
                .filter(held -> held.amount() + item.amount() <= MOST_IN_A_SLOT)
                .findFirst();
    }
}
