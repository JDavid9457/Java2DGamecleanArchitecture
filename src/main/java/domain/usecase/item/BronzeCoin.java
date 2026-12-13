package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/** Picked up on touch: gives coins. */
public class BronzeCoin extends Pickup {

    private static final String COIN_BRONZE_IMAGE = "objects/coin_bronze";
    private static final int COINS = 1;

    public BronzeCoin(GameContext game) {
        super(game);
        name = GameText.BRONZE_COIN;
        down1 = Sprite.tile(COIN_BRONZE_IMAGE);
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.COIN_GAINED.formatted(COINS));
        player.wallet().earn(COINS);
    }

    @Override
    public ItemId id() {
        return ItemId.BRONZE_COIN;
    }
}
