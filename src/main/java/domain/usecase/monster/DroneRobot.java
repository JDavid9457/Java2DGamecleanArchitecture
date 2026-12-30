package domain.usecase.monster;

import java.util.List;
import java.util.stream.Stream;

import domain.model.character.Edge;
import domain.model.game.SoundId;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Battery;
import domain.usecase.item.Flashlight;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.Phone;
import domain.usecase.projectile.Laser;
import domain.usecase.text.GameText;

/**
 * An eye that flies. Its laser is weak and one good hit brings it down, but it
 * sees far and, as soon as it notices the player, it calls the robots around.
 */
public class DroneRobot extends Robot {

    /** How far its call is heard, in tiles. */
    public static final double CALL_TILES = 9;
    /** Frames until it can call again. */
    public static final int CALL_EVERY = 10 * 60;

    private static final int LASER = 2;
    private static final int ALLY_LASER = 3;
    private static final LootTable LOOT = new LootTable()
            .add(3, Battery::new)
            .add(1, Phone::new)
            .add(2, Flashlight::new)
            .add(4, LootTable.money(MoneyCard::new, 2, 1, RANDOM));

    private int framesToCall;

    /** @param game the place, not null */
    public DroneRobot(Surroundings game) {
        super(game, RobotKind.DRONE);
        projectile = new Laser(game, LASER, Edge.BLUNT);
    }

    @Override
    public void takeOver() {
        super.takeOver();
        projectile = new Laser(game, ALLY_LASER, Edge.CUTTING);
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
                .filter(other -> other != this && other instanceof Robot && senses().tilesTo(other) <= CALL_TILES)
                .map(Robot.class::cast).forEach(Robot::hearAlarm);
    }

    @Override
    protected LootTable loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.DRONE_LINES.lines();
    }
}
