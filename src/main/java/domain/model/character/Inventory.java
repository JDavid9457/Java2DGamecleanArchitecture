package domain.model.character;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;

/**
 * Items someone carries, in the order they were added, up to a fixed capacity.
 *
 * @param <T> kind of item
 */
public class Inventory<T> {

    private final int capacity;
    private final List<T> items = new ArrayList<>();

    /**
     * @param capacity most items it can hold, &gt;= 1
     * @throws IllegalArgumentException if capacity is below 1
     */
    public Inventory(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1: " + capacity);
        }
        this.capacity = capacity;
    }

    public int size() {
        return items.size();
    }

    public boolean isFull() {
        return items.size() == capacity;
    }

    /** Places still free. */
    public int freeSlots() {
        return capacity - items.size();
    }

    /** True if index points at an item. */
    public boolean hasItemAt(int index) {
        return index >= 0 && index < items.size();
    }

    /**
     * @param index 0 &lt;= index &lt; size()
     * @throws IndexOutOfBoundsException if there is no item there
     */
    public T get(int index) {
        return items.get(index);
    }

    /** Read-only view of the items, in order. */
    public List<T> items() {
        return Collections.unmodifiableList(items);
    }

    /**
     * Adds at the end.
     *
     * @param item not null
     * @throws NullPointerException  if item is null
     * @throws BusinessException     INVENTORY_FULL if the inventory is full
     */
    public void add(T item) {
        Objects.requireNonNull(item, "item");
        if (isFull()) {
            throw new BusinessException(BusinessErrorMessage.INVENTORY_FULL);
        }
        items.add(item);
    }

    /**
     * Takes out the item at that position; the ones after it move up.
     *
     * @param index 0 &lt;= index &lt; size()
     * @return the item taken out
     * @throws IndexOutOfBoundsException if there is no item there
     */
    public T remove(int index) {
        return items.remove(index);
    }

    /**
     * Takes out that very item (compared with ==, not equals); the ones after it move up.
     *
     * @return true if it was there
     */
    public boolean remove(T item) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) == item) {
                items.remove(i);
                return true;
            }
        }
        return false;
    }

    public void clear() {
        items.clear();
    }
}
