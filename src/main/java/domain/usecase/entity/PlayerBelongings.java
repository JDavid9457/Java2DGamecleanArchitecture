package domain.usecase.entity;

import domain.model.character.Magazine;
import domain.model.character.Pouch;
import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.usecase.item.BareHands;
import domain.usecase.item.Boots;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Gun;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Key;
import domain.usecase.item.NoShield;
import domain.usecase.text.GameText;

/** What the player carries: the bag, the pouch of stones, bottles and bullets, and the rounds chosen for the guns. */
public class PlayerBelongings {

    private final Player player;
    private final ItemPicker hands;
    // Stones (G), bottles (B) and bullets carried
    private final Pouch pouch = new Pouch();
    private final Magazine magazine = new Magazine();

    /**
     * @param player who carries it all, not null
     * @param hands  picks things up and puts them down, not null
     */
    PlayerBelongings(Player player, ItemPicker hands) {
        this.player = player;
        this.hands = hands;
    }

    /** @return the stones, bottles and bullets carried, never null */
    Pouch pouch() {
        return pouch;
    }

    /** No stones, bottles or bullets left, and the usual rounds in the guns. */
    void emptyPouch() {
        pouch.clear();
        magazine.clear();
    }

    public void setItems() {
        player.inventory().clear();
        player.inventory().add(player.equipment().weapon());
        player.inventory().add(player.equipment().shield());
        player.inventory().add(new Key(player.events()));
    }

    /** Whoever survives a crash wakes up with nothing: no weapon, no shield, no money, nothing in the bag. */
    public void loseEverything() {
        player.inventory().clear();
        pouch.clear();
        player.setCoins(0);
        disarm();
    }

    /** Nothing in the hands: neither a weapon nor a shield. */
    public void disarm() {
        player.equip(new BareHands(player.events()));
        player.equip(new NoShield(player.events()));
    }

    /**
     * Uses the item in that inventory slot: each kind of item decides what
     * that means (see {@link Item#useFromInventory}). Does nothing if the slot is empty.
     *
     * @param itemIndex position in the inventory, &gt;= 0
     * @throws BusinessException CANNOT_USE if the item has no use
     */
    public void selectItem(int itemIndex) {
        if (player.inventory().hasItemAt(itemIndex)) {
            player.inventory().get(itemIndex).useFromInventory(player);
        }
    }

    /**
     * Leaves one of the things of that slot on the floor; if it is the one in
     * use, it is put away first. Does nothing if the slot is empty.
     *
     * @param itemIndex position in the inventory, &gt;= 0
     */
    public void dropFromBag(int itemIndex) {
        if (!player.inventory().hasItemAt(itemIndex)) {
            return;
        }
        Item chosen = player.inventory().get(itemIndex);
        if (chosen.amount() == 1) {
            putAway(chosen);
        }
        Item left = ItemBag.takeOut(player.inventory(), chosen, new ItemCatalog(player.events()));
        if (hands.putDown(left)) {
            player.events().playSound(SoundId.BLOCK);
            player.events().showMessage(GameText.ITEM_LEFT.formatted(left.name()));
        } else {
            ItemBag.store(player.inventory(), left);
            player.events().showMessage(GameText.NO_ROOM_ON_THE_FLOOR.text());
        }
    }

    private void putAway(Item item) {
        if (item == player.equipment().weapon()) {
            player.equip(new BareHands(player.events()));
        } else if (item == player.equipment().shield()) {
            player.equip(new NoShield(player.events()));
        } else if (item instanceof BulletproofVest vest && player.isEquipped(vest)) {
            player.equipment().wear(vest);
        } else if (item instanceof Boots boots && player.isEquipped(boots)) {
            player.equipment().wear(boots);
        }
    }

    /** Chooses other bullets for the gun in hand, among the special ones carried, and says which. */
    public void changeRounds() {
        if (!(player.equipment().weapon() instanceof Gun gun) || !gun.takesSpecialRounds()) {
            player.events().showMessage(GameText.NO_ROUNDS_FOR_IT.text());
            return;
        }
        loadOthers();
        player.events().showMessage(GameText.roundsLoaded(loadedRound(gun)));
    }

    /** The guns fire the next kind of special rounds carried from now on; after the last, the usual ones. */
    public void loadOthers() {
        magazine.next(pouch);
        player.events().playSound(SoundId.CURSOR);
    }

    /**
     * @param gun the gun, not null
     * @return what it would fire now: the special rounds chosen while there are some, or its usual ones
     */
    public Ammo loadedRound(Gun gun) {
        return gun.takesSpecialRounds() ? magazine.special(pouch).orElse(gun.ammo()) : gun.ammo();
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
