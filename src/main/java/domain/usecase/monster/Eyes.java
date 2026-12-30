package domain.usecase.monster;

/** Which way a hunter looks for the player. */
public enum Eyes {
    /** It smells or feels them wherever they are, also behind it or behind a wall. */
    ALL_ROUND {
        @Override
        boolean notice(Monster monster) {
            return true;
        }
    },
    /** It only sees what is in front of it, and not through walls; right next to it, it hears them. */
    FORWARD {
        @Override
        boolean notice(Monster monster) {
            return monster.senses().tilesToPrey() <= reach(monster, HEARING_TILES) || monster.senses().preyInFront();
        }
    };

    private static final double HEARING_TILES = 1.1;

    /**
     * @param monster who looks, not null
     * @param tiles   how far it notices anybody, &gt;= 0
     * @return how far it notices its prey: less if it goes silently, except for one that smells
     */
    double reach(Monster monster, double tiles) {
        return this == ALL_ROUND ? tiles : tiles * monster.senses().preyNoticeability();
    }

    /** @return true if it notices the player where they are, however far */
    abstract boolean notice(Monster monster);
}
