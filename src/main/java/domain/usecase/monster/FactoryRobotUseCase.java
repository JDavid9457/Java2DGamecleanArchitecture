package domain.usecase.monster;

import java.util.List;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.CopperWireUseCase;
import domain.usecase.item.MoneyCardUseCase;
import domain.usecase.item.WeaponKitUseCase;
import domain.usecase.item.WoodUseCase;
import domain.usecase.projectile.ClawUseCase;

/**
 * A forklift with a hard hat. It has no gun: when someone is in front of it, it
 * gives a warning and charges at them with its forks. If it runs into
 * something it stays knocked out for a moment, the best one to hack it. On the
 * player's side it digs three times as fast.
 */
public class FactoryRobotUseCase extends AnnouncedRobotUseCase {

    /** Frames from the warning to the charge. */
    public static final int WARNING_FRAMES = 32;
    /** Frames it charges for at most. */
    public static final int CHARGE_FRAMES = 42;
    /** Frames it stays knocked out if it crashes. */
    public static final int CRASH_FRAMES = 100;
    private static final int REST_FRAMES = 90;
    private static final int CHARGE_SPEED = 7;
    private static final int FORKS = 5;
    private static final int STRIKE_EVERY = 6;
    private static final int WORK_POWER = 3;
    private static final ParticleStyle DUST = new ParticleStyle(0xC8B48C, 6, 1, 16);

    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(4, LootTableUseCase.several(CopperWireUseCase::new, 2))
            .add(3, WoodUseCase::new)
            .add(2, WeaponKitUseCase::new)
            .add(2, BatteryUseCase::new)
            .add(3, LootTableUseCase.money(MoneyCardUseCase::new, 3, 1, RANDOM));

    /** @param game the place, not null */
    public FactoryRobotUseCase(Surroundings game) {
        super(game, RobotKindUseCase.FACTORY, new Drill(WARNING_FRAMES, CHARGE_FRAMES, REST_FRAMES),
                GameText.FACTORY_ROBOT_CHARGES);
    }

    @Override
    protected void attack(int sinceItBegan) {
        if (sinceItBegan > 0 && isBlocked()) {
            crash();
            return;
        }
        walkAt(CHARGE_SPEED);
        if (sinceItBegan % STRIKE_EVERY == 0) {
            burst(DUST);
            fireProjectile(new ClawUseCase(game, GameText.ROBOT_FACTORY, FORKS));
        }
    }

    private void crash() {
        events().playSound(SoundId.CLANK);
        burst(DUST);
        holdStill();
        stun(CRASH_FRAMES);
    }

    @Override
    protected void ceaseFire() {
        super.ceaseFire();
        walkAt(ownPace());
    }

    @Override
    protected int workPower() {
        return WORK_POWER;
    }

    @Override
    protected LootTableUseCase loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.FACTORY_ROBOT_LINES.lines();
    }
}
