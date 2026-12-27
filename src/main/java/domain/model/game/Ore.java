package domain.model.game;

/** What can be dug in the mine. */
public enum Ore {
    GOLD(ItemId.GOLD_NUGGET, 80),
    SILVER(ItemId.SILVER_ORE, 30),
    RUBY(ItemId.RUBY, 200);

    private final ItemId item;
    private final int price;

    Ore(ItemId item, int price) {
        this.item = item;
        this.price = price;
    }

    /** @return what comes out of a vein of it */
    public ItemId item() {
        return item;
    }

    /** @return coins it is worth, &gt; 0; whoever buys it pays half */
    public int price() {
        return price;
    }
}
