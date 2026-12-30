package domain.usecase.quest;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.text.gateway.PhraseRepository;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;

/**
 * Something the player has to bring, and how much of it.
 *
 * @param name    what it is called, not null
 * @param needed  how many, &gt;= 1
 * @param carried how many the player carries, not null
 * @param takeOne takes one away from the player, not null
 */
record SupplyUseCase(PhraseRepository name, int needed, ToIntFunction<PlayerUseCase> carried, Consumer<PlayerUseCase> takeOne) {

    SupplyUseCase {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(carried, "carried");
        Objects.requireNonNull(takeOne, "takeOne");
        if (needed < 1) {
            throw new IllegalArgumentException("needed must be >= 1 but was " + needed);
        }
    }

    /** Something kept in the inventory. */
    static SupplyUseCase of(ItemId id, PhraseRepository name, int needed) {
        return new SupplyUseCase(name, needed, playerUseCase -> count(playerUseCase, id), playerUseCase
                -> takeOne(playerUseCase, id));
    }

    /** Something kept in the pouch. */
    static SupplyUseCase of(Ammo kind, PhraseRepository name, int needed) {
        return new SupplyUseCase(name, needed, playerUseCase -> playerUseCase.pouch().count(kind), playerUseCase
                -> playerUseCase.pouch().use(kind, 1));
    }

    boolean isEnough(PlayerUseCase playerUseCase) {
        return carried.applyAsInt(playerUseCase) >= needed;
    }

    void takeFrom(PlayerUseCase playerUseCase) {
        for (int i = 0; i < needed; i++) {
            takeOne.accept(playerUseCase);
        }
    }

    /** @return "Wood 2/5", never more than what is needed */
    String progress(PlayerUseCase playerUseCase) {
        return name.text() + " " + Math.min(needed, carried.applyAsInt(playerUseCase)) + "/" + needed;
    }

    private static int count(PlayerUseCase playerUseCase, ItemId id) {
        return playerUseCase.inventory().items().stream().filter(item -> item.id() == id)
                .mapToInt(ItemUseCase::amount).sum();
    }

    private static void takeOne(PlayerUseCase playerUseCase, ItemId id) {
        playerUseCase.inventory().items().stream().filter(item -> item.id() == id).findFirst()
                .ifPresent(item -> ItemBagUseCase.takeOne(playerUseCase.inventory(), item));
    }
}
