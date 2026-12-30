package domain.usecase.monster;

import domain.usecase.monster.gateway.DeathStyle;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;

/** A thief falls to the ground while the money it stole, if any, flies out of its pockets. */
public class CoinShowerDeathUseCase implements DeathStyle {

    private static final int SHOWER_FRAMES = 40;
    private static final int SHOWER_EVERY = 10;
    private static final ParticleStyle GOLD = new ParticleStyle(0xFFD23C, 7, 2, 20);

    private final DeathStyle lying;

    /** @param fallen how it looks on the ground, not null */
    public CoinShowerDeathUseCase(Sprite fallen) {
        lying = new LyingDeathUseCase(fallen);
    }

    @Override
    public boolean advance(MonsterUseCase dying, int frame) {
        if (dying.carriesLoot() && frame <= SHOWER_FRAMES && frame % SHOWER_EVERY == 1) {
            dying.surroundings().events().playSound(SoundId.COIN);
            dying.burst(GOLD);
        }
        return lying.advance(dying, frame);
    }

    @Override
    public boolean hides(int frame) {
        return lying.hides(frame);
    }
}
