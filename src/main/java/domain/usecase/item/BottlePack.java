package domain.usecase.item;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Sold by the merchant: five bottles to throw, straight into the pouch. */
public class BottlePack extends Pickup {

    private static final String PACK_IMAGE = "objects/bottle_pack";
    private static final int BOTTLES = 5;
    private static final int PRICE = 30;

    public BottlePack(Surroundings game) {
        super(game);
        name = GameText.BOTTLE_PACK;
        down1 = Sprite.tile(PACK_IMAGE);
        description = GameText.itemDescription(name, GameText.BOTTLE_PACK_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.BOTTLES_GAINED.formatted(BOTTLES));
        player.pouch().add(Ammo.BOTTLE, BOTTLES);
    }

    @Override
    public ItemId id() {
        return ItemId.BOTTLE_PACK;
    }
}
