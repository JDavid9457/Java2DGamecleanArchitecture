package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Objects;

/** The top right corner: the clock, the weapon box beside it and the money under it. */
public class TopRightHud {

    private final ClockHud clock;
    private final WeaponHud weapon;
    private final MoneyHud money;

    /** @throws NullPointerException if an argument is null */
    public TopRightHud(ClockHud clock, WeaponHud weapon, MoneyHud money) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.weapon = Objects.requireNonNull(weapon, "weapon");
        this.money = Objects.requireNonNull(money, "money");
    }

    public void draw(Graphics2D g2) {
        Rectangle clockRow = clock.draw(g2);
        weapon.draw(g2, clockRow);
        // Under the weapon box and the clock together, against the right edge
        Rectangle box = weapon.box(clockRow);
        money.draw(g2, box.union(clockRow));
    }
}
