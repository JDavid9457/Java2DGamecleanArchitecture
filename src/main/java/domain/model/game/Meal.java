package domain.model.game;

/** What can be eaten or drunk: what animals leave, and what the restaurant cooks. */
public enum Meal {
    MEAT(ItemId.MEAT, 4, 0, 16),
    EGG(ItemId.EGG, 2, 0, 6),
    AREPA(ItemId.AREPA, 2, 0, 8),
    EMPANADA(ItemId.EMPANADA, 3, 0, 12),
    STEW(ItemId.STEW, 8, 0, 30),
    JUICE(ItemId.JUICE, 1, 3, 10);

    private final ItemId item;
    private final int life;
    private final int mana;
    private final int price;

    Meal(ItemId item, int life, int mana, int price) {
        this.item = item;
        this.life = life;
        this.mana = mana;
        this.price = price;
    }

    /** @return the item it is */
    public ItemId item() {
        return item;
    }

    /** @return life it gives back, &gt; 0; two are a heart */
    public int life() {
        return life;
    }

    /** @return magic it gives back, &gt;= 0 */
    public int mana() {
        return mana;
    }

    /** @return coins it is worth, &gt; 0 */
    public int price() {
        return price;
    }
}
