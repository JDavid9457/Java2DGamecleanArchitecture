package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Screwed on a pistol or a machine gun in the workshop, nobody hears its shots. It can be taken off again. */
public class SilencerUseCase extends ItemUseCase {

    /** What it costs new. */
    public static final int PRICE = 300;

    public SilencerUseCase(GameEvents events) {
        super(events);
        name = GameText.SILENCER;
        image = Sprite.tile("objects/silencer");
        description = GameText.itemDescription(name, GameText.SILENCER_DESCRIPTION);
        price = PRICE;
    }

    /** Opens the workshop: it is put on there. */
    @Override
    public void useFromInventory(ItemUser user) {
        user.openWorkshop();
    }

    @Override
    public ItemId id() {
        return ItemId.SILENCER;
    }
}
