package domain.usecase.animal;

import java.util.List;
import java.util.Objects;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Sprite;
import domain.model.text.gateway.PhraseRepository;
import domain.usecase.monster.LyingDeathUseCase;
import domain.usecase.monster.MonsterUseCase;

/** An animal: it does not talk, it lives outdoors day and night, and it falls to the ground when it dies. */
public abstract class AnimalUseCase extends MonsterUseCase {

    private final PhraseRepository noise;

    /**
     * @param game    the place, not null
     * @param brain   how it behaves, not null
     * @param sprites its pictures, not null
     * @param noise   what is read over its head when it makes itself heard, not null
     */
    protected AnimalUseCase(Surroundings game, MonsterBrain brain, String sprites, PhraseRepository noise) {
        super(game, brain);
        this.noise = Objects.requireNonNull(noise, "noise");
        look().useWalkSprites(sprites);
        useDeath(new LyingDeathUseCase(Sprite.tile(sprites + "_fallen")));
    }

    protected final void walkAt(int pace) {
        defaultSpeed = pace;
        speed = pace;
    }

    protected final void makeNoise() {
        speech().say(noise.text());
    }

    /** No animal goes near where there are shots. */
    @Override
    public void hearShot(int tiles) {
        // It keeps away
    }

    @Override
    protected void complain(List<String> lines) {
        makeNoise();
    }

    @Override
    public boolean isAnimal() {
        return true;
    }

    /** Harmless or not, it can be hunted. */
    @Override
    public boolean canBeShot() {
        return true;
    }

    @Override
    public boolean comesOutAtNight() {
        return true;
    }
}
