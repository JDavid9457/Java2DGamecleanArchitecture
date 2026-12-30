package domain.usecase.villager;

import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.ErrandId;
import domain.model.game.GameMap;
import domain.model.game.ItemId;
import domain.model.game.TileLocation;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.MagicBookUseCase;

/**
 * The book the old man lost in the ruins. It only appears there when he asks
 * for it, so it is also there in games saved before the village existed; if it
 * gets lost again (sold, for instance), it goes back to the ruins.
 */
class LostBookErrandUseCase extends FetchErrandUseCase {

    /** Among the pillars of the ruins. */
    static final TileLocation PLACE = new TileLocation(GameMap.WORLD.ordinal(), 17, 18);
    static final int REWARD = 250;

    LostBookErrandUseCase(Surroundings game) {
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
    protected boolean hasBroughtIt(PlayerUseCase playerUseCase) {
        return carried(playerUseCase).isPresent();
    }

    @Override
    protected String reward(PlayerUseCase playerUseCase) {
        carried(playerUseCase).ifPresent(book -> ItemBagUseCase.takeOne(playerUseCase.inventory(), book));
        playerUseCase.wallet().earn(REWARD);
        return GameText.BOOK_THANKS.formatted(REWARD);
    }

    private static Optional<ItemUseCase> carried(PlayerUseCase playerUseCase) {
        return playerUseCase.inventory().items().stream().filter(LostBookErrandUseCase::isTheBook).findFirst();
    }

    private static boolean isTheBook(ItemUseCase itemUseCase) {
        return itemUseCase != null && itemUseCase.id() == ItemId.MAGIC_BOOK;
    }

    private void leaveTheBookInItsPlace() {
        boolean somewhere = carried(game.player()).isPresent()
                || Stream.of(game.world().objects).flatMap(Stream::of).anyMatch(LostBookErrandUseCase::isTheBook);
        if (!somewhere) {
            int tile = game.dimensions().tileSize();
            ItemUseCase book = new MagicBookUseCase(game.events());
            book.moveTo(PLACE.col() * tile, PLACE.row() * tile);
            game.world().addObject(PLACE.map(), book);
        }
    }
}
