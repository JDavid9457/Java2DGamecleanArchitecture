package domain.usecase.quest;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.text.Phrase;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;

/**
 * Something the player has to bring, and how much of it.
 *
 * @param name    what it is called, not null
 * @param needed  how many, &gt;= 1
 * @param carried how many the player carries, not null
 * @param takeOne takes one away from the player, not null
 */
record Supply(Phrase name, int needed, ToIntFunction<Player> carried, Consumer<Player> takeOne) {

    Supply {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(carried, "carried");
        Objects.requireNonNull(takeOne, "takeOne");
        if (needed < 1) {
            throw new IllegalArgumentException("needed must be >= 1 but was " + needed);
        }
    }

    /** Something kept in the inventory. */
    static Supply of(ItemId id, Phrase name, int needed) {
        return new Supply(name, needed, player -> count(player, id), player -> takeOne(player, id));
    }

    /** Something kept in the pouch. */
    static Supply of(Ammo kind, Phrase name, int needed) {
        return new Supply(name, needed, player -> player.pouch().count(kind), player -> player.pouch().use(kind, 1));
    }

    boolean isEnough(Player player) {
        return carried.applyAsInt(player) >= needed;
    }

    void takeFrom(Player player) {
        for (int i = 0; i < needed; i++) {
            takeOne.accept(player);
        }
    }

    /** @return "Wood 2/5", never more than what is needed */
    String progress(Player player) {
        return name.text() + " " + Math.min(needed, carried.applyAsInt(player)) + "/" + needed;
    }

    private static int count(Player player, ItemId id) {
        return player.inventory().items().stream().filter(item -> item.id() == id).mapToInt(Item::amount).sum();
    }

    private static void takeOne(Player player, ItemId id) {
        player.inventory().items().stream().filter(item -> item.id() == id).findFirst()
                .ifPresent(item -> ItemBag.takeOne(player.inventory(), item));
    }
}
