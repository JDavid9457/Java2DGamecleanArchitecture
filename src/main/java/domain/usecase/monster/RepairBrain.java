package domain.usecase.monster;

import java.util.Objects;

import domain.contracts.MonsterBrain;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;

/** Stands still while it is being repaired: its life comes back little by little, and then it tells whoever is waiting. */
public class RepairBrain implements MonsterBrain {

    /** Frames each point of life takes to come back. */
    public static final int FRAMES_PER_POINT = 15;
    private static final int SOLDER_EVERY = 40;
    private static final ParticleStyle GLOW = new ParticleStyle(0x5CF08A, 4, 1, 16);

    private final Runnable repaired;
    private int frames;

    /** @param repaired what happens when its life is full, not null */
    public RepairBrain(Runnable repaired) {
        this.repaired = Objects.requireNonNull(repaired, "repaired");
    }

    @Override
    public void think(Monster monster) {
        monster.holdStill();
        frames++;
        if (frames % FRAMES_PER_POINT == 0) {
            monster.life().restore(1);
            monster.burst(GLOW);
        }
        if (frames % SOLDER_EVERY == 1) {
            monster.surroundings().events().playSound(SoundId.CLANK);
        }
        if (monster.lifeAtOrBelow(99)) {
            return;
        }
        repaired.run();
    }
}
