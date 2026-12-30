package domain.usecase.monster;

/** Which way a hunter looks for the player. */
public enum EyesUseCase {
    /** It smells or feels them wherever they are, also behind it or behind a wall. */
    ALL_ROUND {
        @Override
        boolean notice(MonsterUseCase monsterUseCase) {
            return true;
        }
    },
    /** It only sees what is in front of it, and not through walls; right next to it, it hears them. */
    FORWARD {
        @Override
        boolean notice(MonsterUseCase monsterUseCase) {
            return monsterUseCase.senses().tilesToPrey() <= reach(monsterUseCase, HEARING_TILES)
                    || monsterUseCase.senses().preyInFront();
        }
    };

    private static final double HEARING_TILES = 1.1;

    /**
     * @param monsterUseCase who looks, not null
     * @param tiles          how far it notices anybody, &gt;= 0
     * @return how far it notices its prey: less if it goes silently, except for one that smells
     */
    double reach(MonsterUseCase monsterUseCase, double tiles) {
        return this == ALL_ROUND ? tiles : tiles * monsterUseCase.senses().preyNoticeability();
    }

    /** @return true if it notices the player where they are, however far */
    abstract boolean notice(MonsterUseCase monsterUseCase);
}
