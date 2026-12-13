package domain.usecase.item;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.validation.Preconditions;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/** Money lying around or dropped by a monster: picked up on touch, it goes to the wallet. */
public abstract class Cash extends Pickup {

    private final int amount;

    /**
     * @param amount how much money it is, &gt;= 1
     * @param image  its picture
     * @throws IllegalArgumentException if amount is less than 1
     */
    protected Cash(GameContext game, int amount, String image) {
        super(game);
        this.amount = Preconditions.requirePositive(amount, "amount");
        down1 = Sprite.tile(image);
    }

    /** @return how much money it is, &gt;= 1 */
    public int amount() {
        return amount;
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.MONEY_GAINED.formatted(amount));
        player.wallet().earn(amount);
    }
}
