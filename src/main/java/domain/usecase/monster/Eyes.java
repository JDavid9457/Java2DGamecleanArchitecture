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
            return monster.tilesToPlayer() <= HEARING_TILES || monster.playerInFront();
        }
    };

    private static final double HEARING_TILES = 1.1;

    /** @return true if it notices the player where they are, however far */
    abstract boolean notice(Monster monster);
}
