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
public final class ItemBagUseCase {

    /** The most items one slot holds. */
    public static final int MOST_IN_A_SLOT = 99;

    private ItemBagUseCase() {
    }

    /**
     * @param inventory   where it would go, not null
     * @param itemUseCase what would go in, not null
     * @return true if it fits: on a stack of its kind or in a free slot
     */
    public static boolean hasRoomFor(Inventory<ItemUseCase> inventory, ItemUseCase itemUseCase) {
        return stackFor(inventory, itemUseCase).isPresent() || !inventory.isFull();
    }

    /**
     * Adds the item: onto a stack of its kind if there is one with room, else in a new slot.
     *
     * @throws NullPointerException if an argument is null
     * @throws BusinessException    INVENTORY_FULL if it does not fit; nothing changes then
     */
    public static void store(Inventory<ItemUseCase> inventory, ItemUseCase itemUseCase) {
        Objects.requireNonNull(itemUseCase, "item");
        Optional<ItemUseCase> stack = stackFor(inventory, itemUseCase);
        if (stack.isPresent()) {
            stack.get().setAmount(stack.get().amount() + itemUseCase.amount());
        } else {
            inventory.add(itemUseCase);
        }
    }

    /**
     * Takes one away: a stack gets one smaller, the last one leaves its slot.
     *
     * @param itemUseCase one that is in the inventory, not null
     */
    public static void takeOne(Inventory<ItemUseCase> inventory, ItemUseCase itemUseCase) {
        if (itemUseCase.amount() > 1) {
            itemUseCase.setAmount(itemUseCase.amount() - 1);
        } else {
            inventory.remove(itemUseCase);
        }
    }

    /**
     * Takes one out to do something else with it: the last one, or another just like those of its stack.
     *
     * @param inventory   where it is, not null
     * @param itemUseCase one that is in the inventory, not null
     * @param catalog     makes the one that leaves a stack, not null
     * @return the one that is no longer in the inventory, never null
     */
    public static ItemUseCase takeOut(Inventory<ItemUseCase> inventory, ItemUseCase itemUseCase,
            ItemCatalogUseCase catalog) {
        ItemUseCase taken = itemUseCase.amount() > 1 ? catalog.anotherLike(itemUseCase) : itemUseCase;
        takeOne(inventory, itemUseCase);
        return taken;
    }

    // A stack of the same kind with room for the newcomer
    private static Optional<ItemUseCase> stackFor(Inventory<ItemUseCase> inventory, ItemUseCase itemUseCase) {
        return inventory.items().stream()
                .filter(held -> held != itemUseCase
                && held.isLike(itemUseCase)).filter(held -> held.amount() + itemUseCase.amount() <= MOST_IN_A_SLOT)
                .findFirst();
    }
}
