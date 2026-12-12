package domain.model.character;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;

/** Coins someone carries. Never negative. */
public class Wallet {

    private int coins;

    /**
     * @param coins starting coins, &gt;= 0
     * @throws IllegalArgumentException if coins is negative
     */
    public Wallet(int coins) {
        this.coins = requireNotNegative(coins);
    }

    public int coins() {
        return coins;
    }

    /**
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void earn(int amount) {
        coins += requireNotNegative(amount);
    }

    /**
     * @param amount &gt;= 0
     * @return true if there are at least that many coins
     * @throws IllegalArgumentException if amount is negative
     */
    public boolean canAfford(int amount) {
        return coins >= requireNotNegative(amount);
    }

    /**
     * @param amount &gt;= 0 and not more than {@link #coins()}
     * @throws IllegalArgumentException if amount is negative
     * @throws BusinessException        NOT_ENOUGH_COINS if there are not enough coins
     */
    public void spend(int amount) {
        if (!canAfford(amount)) {
            throw new BusinessException(BusinessErrorMessage.NOT_ENOUGH_COINS);
        }
        coins -= amount;
    }

    private static int requireNotNegative(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Coins must be >= 0: " + amount);
        }
        return amount;
    }
}
