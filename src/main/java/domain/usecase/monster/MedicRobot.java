package domain.usecase.monster;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.game.SoundId;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.BluePotion;
import domain.usecase.item.Medkit;
import domain.usecase.item.RedPotion;
import domain.usecase.text.GameText;

/**
 * It mends the robots of its side that are near, and goes to them if it has
 * nothing else to do. It has no weapon: when it notices the player, it runs.
 * On the player's side it also heals them, little by little.
 */
public class MedicRobot extends Robot {

    /** How near its patient has to be, in tiles. */
    public static final double CARE_TILES = 3;
    /** Frames each point of life of a robot takes. */
    public static final int MEND_EVERY = 60;
    /** Frames each half heart of the player takes. */
    public static final int HEAL_EVERY = 10 * 60;

    private static final double LOOK_TILES = 8;
    private static final ParticleStyle GLOW = new ParticleStyle(0x5CF08A, 4, 1, 16);
    private static final LootTable LOOT = new LootTable()
            .add(4, Medkit::new)
            .add(3, RedPotion::new)
            .add(2, BluePotion::new);

    private int framesToMend = MEND_EVERY;
    private int framesToHeal = HEAL_EVERY;

    /** @param game the place, not null */
    public MedicRobot(Surroundings game) {
        super(game, RobotKind.MEDIC);
        projectile = null;
    }

    @Override
    public void takeOver() {
        super.takeOver();
        projectile = null;
    }

    @Override
    public void setAction() {
        super.setAction();
        mend();
        if (isUnderControl()) {
            healThePlayer();
        }
    }

    private void mend() {
        framesToMend = Math.max(0, framesToMend - 1);
        if (framesToMend == 0) {
            patient(CARE_TILES).ifPresent(robot -> {
                framesToMend = MEND_EVERY;
                robot.life().restore(1);
                robot.burst(GLOW);
            });
        }
    }

    private void healThePlayer() {
        framesToHeal = Math.max(0, framesToHeal - 1);
        boolean needed = game.player().life().current() < game.player().life().max();
        if (framesToHeal == 0 && needed && senses().tilesToPlayer() <= CARE_TILES) {
            framesToHeal = HEAL_EVERY;
            game.player().life().restore(1);
            events().playSound(SoundId.POWER_UP);
            speech().say(GameText.MEDIC_HEALS.text());
            burst(GLOW);
        }
    }

    // The nearest damaged robot of its side
    private Optional<Robot> patient(double tiles) {
        return Stream.of(game.world().monstersHere())
                .filter(other -> other != this && other instanceof Robot && senses().tilesTo(other) <= tiles)
                .map(Robot.class::cast).filter(this::canMend).min(Comparator.comparingDouble(senses()::tilesTo));
    }

    private boolean canMend(Robot other) {
        return other.isDamaged() && !other.isDying() && other.isOnPlayersSide() == isOnPlayersSide();
    }

    @Override
    public void wander() {
        Optional<Robot> patient = patient(LOOK_TILES);
        if (patient.isPresent() && senses().tilesTo(patient.get()) > CARE_TILES - 1) {
            steps().walkTo(senses().tileOf(patient.get()));
        } else {
            super.wander();
        }
    }

    // It does not go after anybody: it runs
    @Override
    public void chasePrey() {
        steps().fleeFromPlayer();
    }

    @Override
    public boolean hurtsWhoeverItTouches() {
        return false;
    }

    @Override
    protected LootTable loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.MEDIC_LINES.lines();
    }
}
