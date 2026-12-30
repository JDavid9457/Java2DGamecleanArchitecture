package domain.usecase.entity;

import java.util.ArrayList;
import java.util.List;

import domain.model.character.Magazine;
import domain.model.character.Pouch;
import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.usecase.item.BareHandsUseCase;
import domain.usecase.item.BootsUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.EmptyBottleUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.KeyUseCase;
import domain.usecase.item.NoShieldUseCase;

/** What the player carries: the bag, the pouch of stones, bottles and bullets, and the rounds chosen for the guns. */
public class PlayerBelongingsUseCase {

    private final PlayerUseCase playerUseCase;
    private final ItemPickerUseCase hands;
    // Stones (G), bottles (B) and bullets carried
    private final Pouch pouch = new Pouch();
    private final Magazine magazine = new Magazine();

    /**
     * @param playerUseCase who carries it all, not null
     * @param hands         picks things up and puts them down, not null
     */
    PlayerBelongingsUseCase(PlayerUseCase playerUseCase, ItemPickerUseCase hands) {
        this.playerUseCase = playerUseCase;
        this.hands = hands;
    }

    /** @return the stones, bottles and bullets carried, never null */
    Pouch pouch() {
        return pouch;
    }

    /** @return what can be sold, in order: all that is in the bag and then the empty bottles, together */
    public List<ItemUseCase> forSale() {
        List<ItemUseCase> all = new ArrayList<>(playerUseCase.inventory().items());
        if (pouch.count(Ammo.BOTTLE) > 0) {
            EmptyBottleUseCase bottles = new EmptyBottleUseCase(playerUseCase.events());
            bottles.setAmount(pouch.count(Ammo.BOTTLE));
            all.add(bottles);
        }
        return all;
    }

    /** No stones, bottles or bullets left, and the usual rounds in the guns. */
    void emptyPouch() {
        pouch.clear();
        magazine.clear();
    }

    public void setItems() {
        playerUseCase.inventory().clear();
        playerUseCase.inventory().add(playerUseCase.equipment().weapon());
        playerUseCase.inventory().add(playerUseCase.equipment().shield());
        playerUseCase.inventory().add(new KeyUseCase(playerUseCase.events()));
    }

    /** Whoever survives a crash wakes up with nothing: no weapon, no shield, no money, nothing in the bag. */
    public void loseEverything() {
        playerUseCase.inventory().clear();
        pouch.clear();
        playerUseCase.setCoins(0);
        disarm();
    }

    /** Nothing in the hands: neither a weapon nor a shield. */
    public void disarm() {
        playerUseCase.equip(new BareHandsUseCase(playerUseCase.events()));
        playerUseCase.equip(new NoShieldUseCase(playerUseCase.events()));
    }

    /**
     * Uses the item in that inventory slot: each kind of item decides what
     * that means (see {@link ItemUseCase#useFromInventory}). Does nothing if the slot is empty.
     *
     * @param itemIndex position in the inventory, &gt;= 0
     * @throws BusinessException CANNOT_USE if the item has no use
     */
    public void selectItem(int itemIndex) {
        if (playerUseCase.inventory().hasItemAt(itemIndex)) {
            playerUseCase.inventory().get(itemIndex).useFromInventory(playerUseCase);
        }
    }

    /**
     * Leaves one of the things of that slot on the floor; if it is the one in
     * use, it is put away first. Does nothing if the slot is empty.
     *
     * @param itemIndex position in the inventory, &gt;= 0
     */
    public void dropFromBag(int itemIndex) {
        if (!playerUseCase.inventory().hasItemAt(itemIndex)) {
            return;
        }
        ItemUseCase chosen = playerUseCase.inventory().get(itemIndex);
        if (chosen.amount() == 1) {
            putAway(chosen);
        }
        ItemUseCase left = ItemBagUseCase.takeOut(playerUseCase.inventory(), chosen,
                new ItemCatalogUseCase(playerUseCase.events()));
        if (hands.putDown(left)) {
            playerUseCase.events().playSound(SoundId.BLOCK);
            playerUseCase.events().showMessage(GameText.ITEM_LEFT.formatted(left.name()));
        } else {
            ItemBagUseCase.store(playerUseCase.inventory(), left);
            playerUseCase.events().showMessage(GameText.NO_ROOM_ON_THE_FLOOR.text());
        }
    }

    private void putAway(ItemUseCase itemUseCase) {
        if (itemUseCase == playerUseCase.equipment().weapon()) {
            playerUseCase.equip(new BareHandsUseCase(playerUseCase.events()));
        } else if (itemUseCase == playerUseCase.equipment().shield()) {
            playerUseCase.equip(new NoShieldUseCase(playerUseCase.events()));
        } else if (itemUseCase instanceof BulletproofVestUseCase vest && playerUseCase.isEquipped(vest)) {
            playerUseCase.equipment().wear(vest);
        } else if (itemUseCase instanceof BootsUseCase bootsUseCase && playerUseCase.isEquipped(bootsUseCase)) {
            playerUseCase.equipment().wear(bootsUseCase);
        }
    }

    /** Chooses other bullets for the gun in hand, among the special ones carried, and says which. */
    public void changeRounds() {
        if (!(playerUseCase.equipment().weapon() instanceof GunUseCase gunUseCase)
                || !gunUseCase.takesSpecialRounds()) {
            playerUseCase.events().showMessage(GameText.NO_ROUNDS_FOR_IT.text());
            return;
        }
        loadOthers();
        playerUseCase.events().showMessage(GameText.roundsLoaded(loadedRound(gunUseCase)));
    }

    /** The guns fire the next kind of special rounds carried from now on; after the last, the usual ones. */
    public void loadOthers() {
        magazine.next(pouch);
        playerUseCase.events().playSound(SoundId.CURSOR);
    }

    /**
     * @param gunUseCase the gun, not null
     * @return what it would fire now: the special rounds chosen while there are some, or its usual ones
     */
    public Ammo loadedRound(GunUseCase gunUseCase) {
        return gunUseCase.takesSpecialRounds() ? magazine.special(pouch).orElse(gunUseCase.ammo()) : gunUseCase.ammo();
    }

    /** @return small stones carried, 0..99 */
    public int stones() {
        return pouch.count(Ammo.STONE);
    }

    /**
     * Picks up stones (from a broken rock); more than 99 are left behind.
     *
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void addStones(int amount) {
        pouch.add(Ammo.STONE, amount);
    }

    /**
     * Uses up stones (thrown).
     *
     * @param amount 0..stones()
     * @throws IllegalArgumentException if amount is negative or more than carried
     */
    public void useStones(int amount) {
        pouch.use(Ammo.STONE, amount);
    }
}
