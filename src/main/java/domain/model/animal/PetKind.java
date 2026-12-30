package domain.model.animal;

import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.model.text.Phrase;
import domain.usecase.animal.WolfUseCase;

/** The animals that live with people, or at least talk to them: their name, their pictures and the noise they make. */
public enum PetKind {
    DOG(GameText.DOG, "animal/dog", GameText.DOG_NOISE, SoundId.WOOF),
    CAT(GameText.CAT, "animal/cat", GameText.CAT_NOISE, SoundId.MEOW),
    COW(GameText.COW, "animal/cow", GameText.COW_NOISE, SoundId.MOO),
    SHEEP(GameText.SHEEP, "animal/sheep", GameText.SHEEP_NOISE, SoundId.BAA),
    /** Only the one with a collar: the others hunt (see {@link WolfUseCase}). */
    WOLF(GameText.WOLF, "animal/wolf", GameText.WOLF_NOISE, SoundId.HOWL);

    private final Phrase displayName;
    private final String sprites;
    private final Phrase noise;
    private final SoundId sound;

    PetKind(Phrase displayName, String sprites, Phrase noise, SoundId sound) {
        this.displayName = displayName;
        this.sprites = sprites;
        this.noise = noise;
        this.sound = sound;
    }

    public Phrase displayName() {
        return displayName;
    }

    /** @return name of its walking pictures, without direction nor number */
    public String sprites() {
        return sprites;
    }

    /** @return what is read over its head when it makes itself heard */
    public Phrase noise() {
        return noise;
    }

    /** @return how it sounds */
    public SoundId sound() {
        return sound;
    }

    /** @return true if it is bigger than a tile, and is drawn like people */
    public boolean isBig() {
        return this == COW;
    }
}
