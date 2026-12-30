package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.validation.Preconditions;

/**
 * Money lying around or dropped by an enemy: picked up on touch, it goes to
 * the wallet. It is worth its unit (a $20 bill...) times {@link #amount()}, so
 * one bill on the floor can stand for several.
 */
public abstract class CashUseCase extends PickupUseCase {

    private final int unit;

    /**
     * @param unit  how much one of it is worth, &gt;= 1
     * @param imageName its picture
     * @throws IllegalArgumentException if unit is less than 1
     */
    protected CashUseCase(GameEvents events, int unit, String imageName) {
        super(events);
        this.unit = Preconditions.requirePositive(unit, "unit");
        image = Sprite.tile(imageName);
    }

    /** @return how much money it is: its unit times how many, &gt;= 1 */
    public int value() {
        return unit * amount();
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.MONEY_GAINED.formatted(value()));
        user.wallet().earn(value());
    }
}
