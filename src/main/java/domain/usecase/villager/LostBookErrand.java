package domain.usecase.villager;

import java.util.Optional;
import java.util.stream.Stream;

import domain.model.errand.ErrandId;
import domain.model.game.GameMap;
import domain.model.game.ItemId;
import domain.model.game.TileLocation;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.MagicBook;
import domain.usecase.text.GameText;

/**
 * The book the old man lost in the ruins. It only appears there when he asks
 * for it, so it is also there in games saved before the village existed; if it
 * gets lost again (sold, for instance), it goes back to the ruins.
 */
class LostBookErrand extends FetchErrand {

    /** Among the pillars of the ruins. */
    static final TileLocation PLACE = new TileLocation(GameMap.WORLD.ordinal(), 17, 18);
    static final int REWARD = 250;

    LostBookErrand(Surroundings game) {
        super(game, ErrandId.LOST_BOOK);
    }

    @Override
    protected String ask() {
        leaveTheBookInItsPlace();
        return GameText.BOOK_ASKED.text();
    }

    @Override
    protected String remind() {
        leaveTheBookInItsPlace();
        return GameText.BOOK_REMINDER.text();
    }

    @Override
    protected boolean hasBroughtIt(Player player) {
        return carried(player).isPresent();
    }

    @Override
    protected String reward(Player player) {
        carried(player).ifPresent(book -> ItemBag.takeOne(player.inventory(), book));
        player.wallet().earn(REWARD);
        return GameText.BOOK_THANKS.formatted(REWARD);
    }

    private static Optional<Item> carried(Player player) {
        return player.inventory().items().stream().filter(LostBookErrand::isTheBook).findFirst();
    }

    private static boolean isTheBook(Item item) {
        return item != null && item.id() == ItemId.MAGIC_BOOK;
    }

    private void leaveTheBookInItsPlace() {
        boolean somewhere = carried(game.player()).isPresent()
                || Stream.of(game.world().objects).flatMap(Stream::of).anyMatch(LostBookErrand::isTheBook);
        if (!somewhere) {
            int tile = game.dimensions().tileSize();
            Item book = new MagicBook(game.events());
            book.moveTo(PLACE.col() * tile, PLACE.row() * tile);
            game.world().addObject(PLACE.map(), book);
        }
    }
}
