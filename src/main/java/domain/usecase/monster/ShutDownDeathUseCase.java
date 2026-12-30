package domain.usecase.monster;

import domain.usecase.monster.gateway.DeathStyle;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.text.GameText;

/**
 * A machine that is switched off: a last word, its lights go out and it collapses among a few sparks, without blowing
 * up.
 */
public class ShutDownDeathUseCase implements DeathStyle {

    private static final int SPARKLING_FRAMES = 50;
    private static final int SPARKS_EVERY = 16;
    private static final ParticleStyle SPARKS = new ParticleStyle(0x8FD3FF, 4, 1, 16);

    private final DeathStyle lying;

    /** @param fallen how it looks on the ground, with its lights out, not null */
    public ShutDownDeathUseCase(Sprite fallen) {
        lying = new LyingDeathUseCase(fallen);
    }

    @Override
    public boolean advance(MonsterUseCase dying, int frame) {
        if (frame == 1) {
            dying.speech().say(GameText.ROBOT_SHUTS_DOWN.text());
            dying.surroundings().events().playSound(SoundId.BLOCK);
        }
        if (frame <= SPARKLING_FRAMES && frame % SPARKS_EVERY == 1) {
            dying.burst(SPARKS);
        }
        return lying.advance(dying, frame);
    }

    @Override
    public boolean hides(int frame) {
        return lying.hides(frame);
    }
}
