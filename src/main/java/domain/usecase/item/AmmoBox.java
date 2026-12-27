package domain.usecase.item;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Sold by the merchant: bullets for the pistol and the machine gun, straight into the pouch. */
public class AmmoBox extends Pickup {

    private static final String BULLETS_IMAGE = "objects/bullets";
    private static final int BULLETS = 30;
    private static final int PRICE = 25;

    public AmmoBox(Surroundings game) {
        super(game);
        name = GameText.AMMO_BOX;
        down1 = Sprite.tile(BULLETS_IMAGE);
        description = GameText.itemDescription(name, GameText.AMMO_BOX_DESCRIPTION.formatted(BULLETS));
        price = PRICE;
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.BULLETS_GAINED.formatted(BULLETS));
        player.pouch().add(Ammo.BULLET, BULLETS);
    }

    @Override
    public ItemId id() {
        return ItemId.AMMO_BOX;
    }
}
