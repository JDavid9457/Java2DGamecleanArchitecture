package domain.usecase.item;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/**
 * Something lying on the map that the player can take. Each kind of item
 * decides what happens when it is picked up and when it is used from the
 * inventory, so nobody has to ask "what type is this?".
 */
public abstract class Item extends Entity {

    protected int price;
    protected String description = "";
    private int amount = 1;

    protected Item(Surroundings game) {
        super(game);
        type = EntityType.ITEM;
    }

    /**
     * @return the stable name of this kind of item, saved in the save files
     *         and turned back into an item by the ItemCatalog; never null
     */
    public abstract ItemId id();

    /** @return true if alike items share one inventory slot (potions, medkits); by default they do not */
    public boolean stacks() {
        return false;
    }

    /** @return how many of it this slot holds, &gt;= 1 (more than 1 only for items that stack) */
    public int amount() {
        return amount;
    }

    /**
     * @param amount how many of it this slot holds, &gt;= 1
     * @throws IllegalArgumentException if amount is less than 1
     */
    public void setAmount(int amount) {
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be >= 1 but was " + amount);
        }
        this.amount = amount;
    }

    /** What the merchant asks for it, in coins. */
    public int price() {
        return price;
    }

    /** Text shown under the inventory ("[Key]\nIt opens a door."). */
    public String description() {
        return description;
    }

    /**
     * The player touches the item. By default it goes to the inventory.
     *
     * @param player who touches it, not null
     * @return true if the item leaves the map
     * @throws BusinessException INVENTORY_FULL if the player cannot carry it; nothing changes then
     */
    public boolean pickUp(Player player) {
        ItemBag.store(player.inventory(), this);
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.GOT_ITEM.formatted(name));
        return true;
    }

    /**
     * The player presses Enter while facing the item on the map. By default
     * nothing happens.
     *
     * @param player who acts, not null
     * @return true if the item did something (then the player does not swing the weapon)
     */
    public boolean interact(Player player) {
        return false;
    }

    /**
     * The player selects the item in the inventory.
     *
     * @param player who uses it, not null
     * @throws BusinessException CANNOT_USE for items with no use (the default)
     */
    public void useFromInventory(Player player) {
        throw new BusinessException(BusinessErrorMessage.CANNOT_USE);
    }
}
