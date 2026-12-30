package domain.usecase.monster;

import java.util.List;

import domain.model.game.SoundId;
import domain.model.character.Edge;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.Rounds;
import domain.usecase.item.RoundsBox;
import domain.usecase.projectile.Laser;
import domain.usecase.text.GameText;

/** Made for war: after the warning its two cannons let go a volley where it was aiming. Then they have to cool down. */
public class WarRobot extends AnnouncedRobot {

    /** Frames from the warning to the first shot. */
    public static final int WARNING_FRAMES = 36;
    /** Shots in each volley. */
    public static final int VOLLEY = 3;
    /** Frames between two of them. */
    public static final int SHOT_FRAMES = 8;
    /** Frames the cannons take to cool down. */
    public static final int COOLING_FRAMES = 80;
    private static final int LASER = 4;

    private static final LootTable LOOT = new LootTable()
            .add(3, AmmoBox::new)
            .add(3, GrenadePack::new)
            .add(2, events -> new RoundsBox(events, Rounds.SHOCK))
            .add(2, events -> new RoundsBox(events, Rounds.EXPLOSIVE))
            .add(3, LootTable.money(MoneyCard::new, 4, 2, RANDOM))
            .jackpot(4, LootTable.money(MoneyCard::new, 5, 4, RANDOM));

    /** @param game the place, not null */
    public WarRobot(Surroundings game) {
        super(game, RobotKind.WAR, new Drill(WARNING_FRAMES, (VOLLEY - 1) * SHOT_FRAMES + 1, COOLING_FRAMES),
                GameText.WAR_ROBOT_AIMS);
    }

    @Override
    protected void attack(int sinceItBegan) {
        holdStill();
        if (sinceItBegan % SHOT_FRAMES == 0) {
            fireProjectile(new Laser(game, LASER, isOnPlayersSide() ? Edge.CUTTING : Edge.BLUNT));
            events().playSound(SoundId.LASER);
        }
    }

    @Override
    protected LootTable loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.WAR_ROBOT_LINES.lines();
    }
}
