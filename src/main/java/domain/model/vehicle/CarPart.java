package domain.model.vehicle;

/** The parts the old truck is missing. */
public enum CarPart {
    WHEEL(2),
    ENGINE(1),
    FUEL(1);

    private final int needed;

    CarPart(int needed) {
        this.needed = needed;
    }

    /** @return how many of them the truck takes, &gt;= 1 */
    public int needed() {
        return needed;
    }
}
