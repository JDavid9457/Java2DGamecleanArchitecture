package domain.usecase.save;

import java.util.Optional;

import domain.model.game.ItemId;

/** Reads item ids back from saved text. */
final class ItemIdsUseCase {

    private ItemIdsUseCase() {
    }

    /** @return the id with that name, or empty if no item is called so (a damaged or newer save) */
    static Optional<ItemId> parse(String name) {
        for (ItemId id : ItemId.values()) {
            if (id.name().equals(name)) {
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }
}
