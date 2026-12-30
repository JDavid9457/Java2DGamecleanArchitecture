package domain.usecase.monster;

import java.util.List;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.item.MoneyCardUseCase;
import domain.usecase.item.PhoneUseCase;
import domain.usecase.projectile.LaserUseCase;

/**
 * An eye that flies. Its laser is weak and one good hit brings it down, but it
 * sees far and, as soon as it notices the player, it calls the robots around.
 */
public class DroneRobotUseCase extends RobotUseCase {

    /** How far its call is heard, in tiles. */
    public static final double CALL_TILES = 9;
    /** Frames until it can call again. */
    public static final int CALL_EVERY = 10 * 60;

    private static final int LASER = 2;
    private static final int ALLY_LASER = 3;
    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(3, BatteryUseCase::new)
            .add(1, PhoneUseCase::new)
            .add(2, FlashlightUseCase::new)
            .add(4, LootTableUseCase.money(MoneyCardUseCase::new, 2, 1, RANDOM));

    private int framesToCall;

    /** @param game the place, not null */
    public DroneRobotUseCase(Surroundings game) {
        super(game, RobotKindUseCase.DRONE);
        projectile = new LaserUseCase(game, LASER, Edge.BLUNT);
    }

    @Override
    public void takeOver() {
        super.takeOver();
        projectile = new LaserUseCase(game, ALLY_LASER, Edge.CUTTING);
    }

    @Override
    public void setAction() {
        super.setAction();
        framesToCall = Math.max(0, framesToCall - 1);
        if (framesToCall == 0 && isHostile() && isOnGuard()) {
            framesToCall = CALL_EVERY;
            callTheOthers();
        }
    }

    private void callTheOthers() {
        events().playSound(SoundId.ALARM);
        speech().say(GameText.DRONE_CALLS.text());
        Stream.of(game.world().monstersHere())
                .filter(other -> other != this && other instanceof RobotUseCase
                && senses().tilesTo(other) <= CALL_TILES)
                .map(RobotUseCase.class::cast).forEach(RobotUseCase::hearAlarm);
    }

    @Override
    protected LootTableUseCase loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.DRONE_LINES.lines();
    }
}
