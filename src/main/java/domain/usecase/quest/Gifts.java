package domain.usecase.quest;

import java.util.Objects;

import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;

/** What the player is given in the story. */
final class Gifts {

    private final Surroundings game;

    /** @param game the place, not null */
    Gifts(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * Into the player's bag; if it is full, it is left at their feet.
     *
     * @param item what they are given, not null
     */
    void give(Item item) {
        Player player = game.player();
        if (ItemBag.hasRoomFor(player.inventory(), item)) {
            ItemBag.store(player.inventory(), item);
        } else {
            item.moveTo(player.worldX(), player.worldY());
            game.world().addObject(game.world().currentMap(), item);
        }
    }
}
