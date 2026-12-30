package domain.usecase.monster;

import java.util.List;

import domain.usecase.entity.Surroundings;
import domain.usecase.item.Battery;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.WeaponKit;
import domain.usecase.projectile.Claw;
import domain.usecase.text.GameText;

/**
 * The one that opens the way for the army, on its tracks. It has no gun: it
 * has to get close, and then its claws hit hard. On the player's side it digs
 * twice as fast.
 */
public class SapperRobot extends Robot {

    /** How far its claws get, in tiles. */
    public static final double REACH_TILES = 1.5;

    private static final int CLAW = 5;
    private static final int ALLY_CLAW = 7;
    private static final int WORK_POWER = 2;
    private static final LootTable LOOT = new LootTable()
            .add(3, GrenadePack::new)
            .add(3, WeaponKit::new)
            .add(2, Battery::new)
            .add(3, LootTable.money(MoneyCard::new, 3, 1, RANDOM));

    /** @param game the place, not null */
    public SapperRobot(Surroundings game) {
        super(game, RobotKind.SAPPER);
        projectile = new Claw(game, GameText.ROBOT_SAPPER, CLAW);
    }

    @Override
    public void takeOver() {
        super.takeOver();
        projectile = new Claw(game, GameText.ROBOT_SAPPER, ALLY_CLAW);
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
    protected LootTable loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.SAPPER_LINES.lines();
    }
}
