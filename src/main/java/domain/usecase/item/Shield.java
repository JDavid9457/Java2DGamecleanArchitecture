package domain.usecase.item;

import domain.model.validation.Preconditions;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** Held in the shield hand. Selecting it in the inventory equips it. */
public abstract class Shield extends Item {

    private final int defenseValue;

    /**
     * @param defenseValue multiplied by the player's dexterity, &gt;= 0
     * @throws IllegalArgumentException if defenseValue is negative
     */
    protected Shield(GameContext game, int defenseValue) {
        super(game);
        this.defenseValue = Preconditions.requireNonNegative(defenseValue, "defenseValue");
    }

    /** Multiplied by the player's dexterity to get the defense. */
    public int defenseValue() {
        return defenseValue;
    }

    @Override
    public void useFromInventory(Player player) {
        player.equip(this);
    }
}
