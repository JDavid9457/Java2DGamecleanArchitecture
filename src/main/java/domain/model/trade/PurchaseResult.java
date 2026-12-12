package domain.model.trade;

/** Outcome of trying to buy an item. */
public enum PurchaseResult {
    APPROVED,
    NOT_ENOUGH_COINS,
    INVENTORY_FULL
}
