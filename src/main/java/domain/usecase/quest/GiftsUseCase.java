package domain.usecase.quest;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;

/** What the player is given in the story. */
final class GiftsUseCase {

    private final Surroundings game;

    /** @param game the place, not null */
    GiftsUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * Into the player's bag; if it is full, it is left at their feet.
     *
     * @param itemUseCase what they are given, not null
     */
    void give(ItemUseCase itemUseCase) {
        PlayerUseCase playerUseCase = game.player();
        if (ItemBagUseCase.hasRoomFor(playerUseCase.inventory(), itemUseCase)) {
            ItemBagUseCase.store(playerUseCase.inventory(), itemUseCase);
        } else {
            itemUseCase.moveTo(playerUseCase.worldX(), playerUseCase.worldY());
            game.world().addObject(game.world().currentMap(), itemUseCase);
        }
    }
}
