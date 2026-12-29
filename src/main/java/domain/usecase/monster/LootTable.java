package domain.usecase.monster;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.random.RandomGenerator;

import domain.model.gateways.GameEvents;
import domain.usecase.item.Cash;
import domain.usecase.item.Item;

/**
 * What an enemy may carry: each kind of thing with a weight, the higher the
 * more often. A beaten enemy leaves one or two things picked at random, and
 * now and then one of them carries a lot of money (a jackpot).
 */
public final class LootTable {

    /** The most things it leaves when beaten. */
    public static final int MOST_DROPS = 2;

    private record Entry(int weight, Function<GameEvents, Item> make) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private int totalWeight;
    private Function<GameEvents, Item> jackpot;
    private int jackpotOneIn;

    /**
     * @param weight how likely compared with the other entries, &gt;= 1
     * @param make   builds the thing, not null
     * @return this table
     * @throws IllegalArgumentException if weight is below 1
     */
    public LootTable add(int weight, Function<GameEvents, Item> make) {
        if (weight < 1) {
            throw new IllegalArgumentException("weight must be >= 1 but was " + weight);
        }
        entries.add(new Entry(weight, Objects.requireNonNull(make, "make")));
        totalWeight += weight;
        return this;
    }

    /**
     * @param oneIn how rare: one enemy in that many carries it, &gt;= 1
     * @param make  builds the big money, not null
     * @return this table
     */
    public LootTable jackpot(int oneIn, Function<GameEvents, Item> make) {
        this.jackpotOneIn = Math.max(1, oneIn);
        this.jackpot = Objects.requireNonNull(make, "make");
        return this;
    }

    /**
     * @param make  builds one, not null
     * @param units how many come together, &gt;= 1
     * @return a maker of that many of them in one stack
     */
    public static Function<GameEvents, Item> several(Function<GameEvents, Item> make, int units) {
        return events -> {
            Item stack = make.apply(events);
            stack.setAmount(units);
            return stack;
        };
    }

    /**
     * Money that stands for several of its unit.
     *
     * @param make   builds one, not null
     * @param units  how many steps of its unit it may be: 1..units, &gt;= 1
     * @param step   how many of its unit one step is, &gt;= 1
     * @param random picks how many steps, not null
     * @return a maker of that money
     */
    public static Function<GameEvents, Item> money(Function<GameEvents, Cash> make, int units, int step,
            RandomGenerator random) {
        return events -> {
            Cash cash = make.apply(events);
            cash.setAmount(step * (1 + random.nextInt(units)));
            return cash;
        };
    }

    /**
     * @param events  the game the things belong to
     * @param random the dice, not null
     * @return one or two things, plus the jackpot when it comes up; never null
     */
    public List<Item> roll(GameEvents events, RandomGenerator random) {
        List<Item> loot = new ArrayList<>();
        int drops = 1 + random.nextInt(MOST_DROPS);
        for (int i = 0; i < drops && totalWeight > 0; i++) {
            loot.add(pick(random).make().apply(events));
        }
        if (jackpot != null && random.nextInt(jackpotOneIn) == 0) {
            loot.add(jackpot.apply(events));
        }
        return loot;
    }

    private Entry pick(RandomGenerator random) {
        int roll = random.nextInt(totalWeight);
        for (Entry entry : entries) {
            roll -= entry.weight();
            if (roll < 0) {
                return entry;
            }
        }
        return entries.get(entries.size() - 1);
    }
}
