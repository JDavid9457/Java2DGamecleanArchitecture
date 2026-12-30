package domain.usecase.monster;

import domain.model.character.Gauge;
import domain.model.rules.gateway.DifficultyRules;

/**
 * Keeps the life of an enemy up to the level of the player: when they level
 * up it has more, as badly hurt as it was. Whoever is on their side, or
 * harms nobody, stays as it is.
 */
class ToughnessUseCase {

    private static final int NONE = 0;

    private final MonsterUseCase monsterUseCase;
    // The level its life is for, and the life it has by itself
    private int level = NONE;
    private int ownLife;

    /** @param monsterUseCase whose life it is, not null */
    ToughnessUseCase(MonsterUseCase monsterUseCase) {
        this.monsterUseCase = monsterUseCase;
    }

    /** Its life is another one now: that is the one that will grow. */
    void forget() {
        level = NONE;
    }

    /**
     * @param rules       how much it grows, not null
     * @param playerLevel the level of the player now, &gt;= 1
     */
    void keepUp(DifficultyRules rules, int playerLevel) {
        if (level == playerLevel || !monsterUseCase.isHostile() || monsterUseCase.isDying()) {
            return;
        }
        Gauge life = monsterUseCase.life();
        if (level == NONE) {
            ownLife = life.max();
        }
        level = playerLevel;
        int before = life.max();
        int now = rules.lifeAt(ownLife, playerLevel);
        int left = before == 0 ? now : Math.ceilDiv(life.current() * now, before);
        life.changeMax(now);
        life.restore(Math.max(0, left - life.current()));
    }
}
