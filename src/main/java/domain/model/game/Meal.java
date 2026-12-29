package domain.model.game;

/** What animals leave to eat. */
public enum Meal {
    MEAT(ItemId.MEAT, 4, 16),
    EGG(ItemId.EGG, 2, 6);

    private final ItemId item;
    private final int life;
    private final int price;

    Meal(ItemId item, int life, int price) {
        this.item = item;
        this.life = life;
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

    /** @return coins it is worth, &gt; 0 */
    public int price() {
        return price;
    }
}
