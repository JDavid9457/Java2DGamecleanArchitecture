package domain.usecase.item;

import java.util.Objects;

import domain.usecase.item.gateway.ItemUser;
import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.text.gateway.PhraseRepository;
import domain.usecase.object.WorldObjectUseCase;

/**
 * Something lying on the map that the player can take. Each kind of item
 * decides what happens when it is picked up and when it is used from the
 * inventory, so nobody has to ask "what type is this?".
 */
public abstract class ItemUseCase extends WorldObjectUseCase {

    private final GameEvents events;
    protected Sprite image;
    protected int price;
    protected PhraseRepository description = () -> "";
    private int amount = 1;

    protected ItemUseCase(GameEvents events) {
        this.events = Objects.requireNonNull(events, "events");
    }

    /**
     * @return the stable name of this kind of item, saved in the save files
     *         and turned back into an item by the ItemCatalogUseCase; never null
     */
    public abstract ItemId id();

    /** @return how many of it this slot holds, &gt;= 1: alike items share one inventory slot */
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

    /**
     * @param other not null
     * @return true if they are so alike that they can share a slot
     */
    public boolean isLike(ItemUseCase other) {
        return id() == other.id();
    }

    /** @return its picture, on the map and in the inventory */
    public Sprite image() {
        return image;
    }

    /** @return how much slower whoever carries it walks, &gt;= 0; most things weigh nothing */
    public int load() {
        return 0;
    }

    /** @return a short mark shown on its picture ("+2" on an improved weapon), empty for most things */
    public String mark() {
        return "";
    }

    /** Where to report what happens (messages, dialogues, sounds). */
    protected GameEvents events() {
        return events;
    }

    /** What the merchant asks for it, in coins. */
    public int price() {
        return price;
    }

    /** Text shown under the inventory ("[Key]\nIt opens a door."). */
    public String description() {
        return description.text();
    }

    /**
     * The player touches the item. By default it goes to the inventory.
     *
     * @param user   who touches it, not null
     * @return true if the item leaves the map
     * @throws BusinessException INVENTORY_FULL if the player cannot carry it; nothing changes then
     */
    public boolean pickUp(ItemUser user) {
        ItemBagUseCase.store(user.inventory(), this);
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.GOT_ITEM.formatted(name));
        return true;
    }

    /**
     * The player presses Enter while facing the item on the map. By default
     * nothing happens.
     *
     * @param user   who acts, not null
     * @return true if the item did something (then the player does not swing the weapon)
     */
    public boolean interact(ItemUser user) {
        return false;
    }

    /**
     * The player selects the item in the inventory.
     *
     * @param user   who uses it, not null
     * @throws BusinessException CANNOT_USE for items with no use (the default)
     */
    public void useFromInventory(ItemUser user) {
        throw new BusinessException(BusinessErrorMessage.CANNOT_USE);
    }
}
