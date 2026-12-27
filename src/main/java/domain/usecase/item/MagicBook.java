package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** The book of spells the old man lost. It is good for nothing but giving it back. */
public class MagicBook extends Item {

    private static final String BOOK_IMAGE = "objects/magic_book";

    public MagicBook(GameEvents events) {
        super(events);
        name = GameText.MAGIC_BOOK;
        image = Sprite.tile(BOOK_IMAGE);
        description = GameText.itemDescription(name, GameText.MAGIC_BOOK_DESCRIPTION);
    }

    @Override
    public ItemId id() {
        return ItemId.MAGIC_BOOK;
    }
}
