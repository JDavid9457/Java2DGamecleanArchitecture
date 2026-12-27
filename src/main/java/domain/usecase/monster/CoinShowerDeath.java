package domain.usecase.monster;

import domain.model.game.SoundId;
import domain.usecase.entity.ParticleStyle;

/** A thief blinks away while the money it stole, if any, flies out of its pockets. */
public class CoinShowerDeath implements DeathStyle {

    private static final int SHOWER_EVERY = 10;
    private static final ParticleStyle GOLD = new ParticleStyle(0xFFD23C, 7, 2, 20);

    private final DeathStyle blink = new BlinkDeath();

    @Override
    public boolean advance(Monster dying, int frame) {
        if (dying.carriesLoot() && frame % SHOWER_EVERY == 1) {
            dying.surroundings().events().playSound(SoundId.COIN);
            dying.burst(GOLD);
        }
        return blink.advance(dying, frame);
    }

    @Override
    public boolean hides(int frame) {
        return blink.hides(frame);
    }
}
