package domain.usecase.monster;

import java.util.List;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.SoundId;
import domain.model.item.Rounds;
import domain.model.text.GameText;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.GrenadePackUseCase;
import domain.usecase.item.MoneyCardUseCase;
import domain.usecase.item.RoundsBoxUseCase;
import domain.usecase.projectile.MissileUseCase;

/**
 * A tank with a head and two arms, and its missiles on top: slow and very
 * hard. There are two designs: the one with a launcher on each side fires one
 * missile, and the one with all its tubes over its head, two in a row. Both
 * give a long warning; each missile blows up where it hits, also beside its
 * own companions.
 */
public class MissileRobotUseCase extends AnnouncedRobotUseCase {

    /** Frames from the warning to the missile. */
    public static final int WARNING_FRAMES = 50;
    /** Frames from the first missile to the second one, if it fires two. */
    public static final int SECOND_FRAMES = 24;
    /** Frames until the next one is ready. */
    public static final int LOADING_FRAMES = 150;

    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(4, events -> new RoundsBoxUseCase(events, Rounds.EXPLOSIVE))
            .add(3, GrenadePackUseCase::new)
            .add(2, LootTableUseCase.several(BatteryUseCase::new, 2))
            .add(3, LootTableUseCase.money(MoneyCardUseCase::new, 5, 2, RANDOM))
            .jackpot(3, LootTableUseCase.money(MoneyCardUseCase::new, 5, 4, RANDOM));

    /**
     * @param game   the place, not null
     * @param design {@link RobotKindUseCase#MISSILE} or {@link RobotKindUseCase#ROCKET}
     */
    public MissileRobotUseCase(Surroundings game, RobotKindUseCase design) {
        super(game, design, new Drill(WARNING_FRAMES, design == RobotKindUseCase.ROCKET ? SECOND_FRAMES + 1 : 1,
                LOADING_FRAMES),
                GameText.MISSILE_ROBOT_AIMS);
    }

    @Override
    protected void attack(int sinceItBegan) {
        holdStill();
        if (sinceItBegan % SECOND_FRAMES == 0) {
            fireProjectile(new MissileUseCase(game));
            events().playSound(SoundId.MISSILE);
        }
    }

    @Override
    protected LootTableUseCase loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.MISSILE_ROBOT_LINES.lines();
    }
}
