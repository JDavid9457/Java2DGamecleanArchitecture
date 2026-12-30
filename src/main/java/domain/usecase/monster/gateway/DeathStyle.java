package domain.usecase.monster.gateway;

import domain.usecase.monster.MonsterUseCase;

/**
 * How a monster dies: what is seen and heard from the moment it has no life
 * left until it is taken off the map. Each kind of monster has its own.
 */
public interface DeathStyle {

    /**
     * One more frame of dying.
     *
     * @param dying who dies, not null
     * @param frame frames since it began to die: 1 the first time
     * @return true when it is over and it can be taken off the map
     */
    boolean advance(MonsterUseCase dying, int frame);

    /**
     * @param frame frames since it began to die, &gt;= 1
     * @return true if it is not drawn in that frame; by default it always is
     */
    default boolean hides(int frame) {
        return false;
    }
}
