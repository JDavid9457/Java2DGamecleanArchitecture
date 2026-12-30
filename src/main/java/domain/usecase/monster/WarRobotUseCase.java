package domain.usecase.monster;

import java.util.List;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.game.SoundId;
import domain.model.item.Rounds;
import domain.model.text.GameText;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.GrenadePackUseCase;
import domain.usecase.item.MoneyCardUseCase;
import domain.usecase.item.RoundsBoxUseCase;
import domain.usecase.projectile.LaserUseCase;

/** Made for war: after the warning its two cannons let go a volley where it was aiming. Then they have to cool down. */
public class WarRobotUseCase extends AnnouncedRobotUseCase {

    /** Frames from the warning to the first shot. */
    public static final int WARNING_FRAMES = 36;
    /** Shots in each volley. */
    public static final int VOLLEY = 3;
    /** Frames between two of them. */
    public static final int SHOT_FRAMES = 8;
    /** Frames the cannons take to cool down. */
    public static final int COOLING_FRAMES = 80;
    private static final int LASER = 4;

    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(3, AmmoBoxUseCase::new)
            .add(3, GrenadePackUseCase::new)
            .add(2, events -> new RoundsBoxUseCase(events, Rounds.SHOCK))
            .add(2, events -> new RoundsBoxUseCase(events, Rounds.EXPLOSIVE))
            .add(3, LootTableUseCase.money(MoneyCardUseCase::new, 4, 2, RANDOM))
            .jackpot(4, LootTableUseCase.money(MoneyCardUseCase::new, 5, 4, RANDOM));

    /** @param game the place, not null */
    public WarRobotUseCase(Surroundings game) {
        super(game, RobotKindUseCase.WAR, new Drill(WARNING_FRAMES, (VOLLEY - 1) * SHOT_FRAMES + 1, COOLING_FRAMES),
                GameText.WAR_ROBOT_AIMS);
    }

    @Override
    protected void attack(int sinceItBegan) {
        holdStill();
        if (sinceItBegan % SHOT_FRAMES == 0) {
            fireProjectile(new LaserUseCase(game, LASER, isOnPlayersSide() ? Edge.CUTTING : Edge.BLUNT));
            events().playSound(SoundId.LASER);
        }
    }

    @Override
    protected LootTableUseCase loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.WAR_ROBOT_LINES.lines();
    }
}
