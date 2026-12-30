package domain.usecase.monster;

import java.util.List;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.text.GameText;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.GrenadePackUseCase;
import domain.usecase.item.MoneyCardUseCase;
import domain.usecase.item.WeaponKitUseCase;
import domain.usecase.projectile.ClawUseCase;

/**
 * The one that opens the way for the army, on its tracks. It has no gun: it
 * has to get close, and then its claws hit hard. On the player's side it digs
 * twice as fast.
 */
public class SapperRobotUseCase extends RobotUseCase {

    /** How far its claws get, in tiles. */
    public static final double REACH_TILES = 1.5;

    private static final int CLAW = 5;
    private static final int ALLY_CLAW = 7;
    private static final int WORK_POWER = 2;
    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(3, GrenadePackUseCase::new)
            .add(3, WeaponKitUseCase::new)
            .add(2, BatteryUseCase::new)
            .add(3, LootTableUseCase.money(MoneyCardUseCase::new, 3, 1, RANDOM));

    /** @param game the place, not null */
    public SapperRobotUseCase(Surroundings game) {
        super(game, RobotKindUseCase.SAPPER);
        projectile = new ClawUseCase(game, GameText.ROBOT_SAPPER, CLAW);
    }

    @Override
    public void takeOver() {
        super.takeOver();
        projectile = new ClawUseCase(game, GameText.ROBOT_SAPPER, ALLY_CLAW);
    }

    @Override
    public double reachTiles() {
        return REACH_TILES;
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
        return GameText.SAPPER_LINES.lines();
    }
}
