package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import org.junit.jupiter.api.Test;

class WalletTest {

    private final Wallet wallet = new Wallet(10);

    @Test
    void earnAddsCoins() {
        wallet.earn(5);
        assertEquals(15, wallet.coins());
    }

    @Test
    void spendTakesCoinsAway() {
        wallet.spend(10);
        assertEquals(0, wallet.coins());
    }

    @Test
    void cannotSpendMoreThanItHas() {
        assertFalse(wallet.canAfford(11));
        assertTrue(wallet.canAfford(10));
        BusinessException error = assertThrows(BusinessException.class, () -> wallet.spend(11));
        assertEquals(BusinessErrorMessage.NOT_ENOUGH_COINS, error.error());
        assertEquals(10, wallet.coins());
    }

    @Test
    void negativeAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Wallet(-1));
        assertThrows(IllegalArgumentException.class, () -> wallet.earn(-1));
        assertThrows(IllegalArgumentException.class, () -> wallet.spend(-1));
    }
}
