package domain.usecase.monster;

import java.util.List;

import domain.model.game.SoundId;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Battery;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.Rounds;
import domain.usecase.item.RoundsBox;
import domain.usecase.projectile.Missile;
import domain.usecase.text.GameText;

/**
 * A tank with a head and two arms, and its missiles on top: slow and very
 * hard. There are two designs: the one with a launcher on each side fires one
 * missile, and the one with all its tubes over its head, two in a row. Both
 * give a long warning; each missile blows up where it hits, also beside its
 * own companions.
 */
public class MissileRobot extends AnnouncedRobot {

    /** Frames from the warning to the missile. */
    public static final int WARNING_FRAMES = 50;
    /** Frames from the first missile to the second one, if it fires two. */
    public static final int SECOND_FRAMES = 24;
    /** Frames until the next one is ready. */
    public static final int LOADING_FRAMES = 150;

    private static final LootTable LOOT = new LootTable()
            .add(4, events -> new RoundsBox(events, Rounds.EXPLOSIVE))
            .add(3, GrenadePack::new)
            .add(2, LootTable.several(Battery::new, 2))
            .add(3, LootTable.money(MoneyCard::new, 5, 2, RANDOM))
            .jackpot(3, LootTable.money(MoneyCard::new, 5, 4, RANDOM));

    /**
     * @param game   the place, not null
     * @param design {@link RobotKind#MISSILE} or {@link RobotKind#ROCKET}
     */
    public MissileRobot(Surroundings game, RobotKind design) {
        super(game, design, new Drill(WARNING_FRAMES, design == RobotKind.ROCKET ? SECOND_FRAMES + 1 : 1, LOADING_FRAMES),
                GameText.MISSILE_ROBOT_AIMS);
    }

    @Override
    protected void attack(int sinceItBegan) {
        holdStill();
        if (sinceItBegan % SECOND_FRAMES == 0) {
            fireProjectile(new Missile(game));
            events().playSound(SoundId.MISSILE);
        }
    }

    @Override
    protected LootTable loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.MISSILE_ROBOT_LINES.lines();
    }
}
