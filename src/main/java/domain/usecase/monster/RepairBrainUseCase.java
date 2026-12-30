package domain.usecase.monster;

import java.util.Objects;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;

/**
 * Stands still while it is being repaired: its life comes back little by little, and then it tells whoever is waiting.
 */
public class RepairBrainUseCase implements MonsterBrain {

    /** Frames each point of life takes to come back. */
    public static final int FRAMES_PER_POINT = 15;
    private static final int SOLDER_EVERY = 40;
    private static final ParticleStyle GLOW = new ParticleStyle(0x5CF08A, 4, 1, 16);

    private final Runnable repaired;
    private int frames;

    /** @param repaired what happens when its life is full, not null */
    public RepairBrainUseCase(Runnable repaired) {
        this.repaired = Objects.requireNonNull(repaired, "repaired");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        monsterUseCase.holdStill();
        frames++;
        if (frames % FRAMES_PER_POINT == 0) {
            monsterUseCase.life().restore(1);
            monsterUseCase.burst(GLOW);
        }
        if (frames % SOLDER_EVERY == 1) {
            monsterUseCase.surroundings().events().playSound(SoundId.CLANK);
        }
        if (monsterUseCase.lifeAtOrBelow(99)) {
            return;
        }
        repaired.run();
    }
}
