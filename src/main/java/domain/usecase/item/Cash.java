package domain.usecase.item;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.validation.Preconditions;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/**
 * Money lying around or dropped by an enemy: picked up on touch, it goes to
 * the wallet. It is worth its unit (a $20 bill...) times {@link #amount()}, so
 * one bill on the floor can stand for several.
 */
public abstract class Cash extends Pickup {

    private final int unit;

    /**
     * @param unit  how much one of it is worth, &gt;= 1
     * @param image its picture
     * @throws IllegalArgumentException if unit is less than 1
     */
    protected Cash(Surroundings game, int unit, String image) {
        super(game);
        this.unit = Preconditions.requirePositive(unit, "unit");
        down1 = Sprite.tile(image);
    }

    /** @return how much money it is: its unit times how many, &gt;= 1 */
    public int value() {
        return unit * amount();
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.MONEY_GAINED.formatted(value()));
        player.wallet().earn(value());
    }
}
