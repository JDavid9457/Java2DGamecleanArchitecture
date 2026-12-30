package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.gateway.GameEvents;
import domain.model.validation.Preconditions;

/** Held in the shield hand. Selecting it in the inventory equips it. */
public abstract class ShieldUseCase extends ItemUseCase {

    private final int defenseValue;

    /**
     * @param defenseValue multiplied by the player's dexterity, &gt;= 0
     * @throws IllegalArgumentException if defenseValue is negative
     */
    protected ShieldUseCase(GameEvents events, int defenseValue) {
        super(events);
        this.defenseValue = Preconditions.requireNonNegative(defenseValue, "defenseValue");
    }

    /** Multiplied by the player's dexterity to get the defense. */
    public int defenseValue() {
        return defenseValue;
    }

    /** @return false if there is nothing to raise */
    public boolean canBeRaised() {
        return true;
    }

    @Override
    public void useFromInventory(ItemUser user) {
        user.equip(this);
    }
}
