package domain.usecase.animal;

import domain.model.game.SoundId;
import domain.usecase.text.GameText;

/** The animals that live with the people of the town: their name, their pictures and the noise they make. */
public enum PetKind {
    DOG(GameText.DOG, "animal/dog", GameText.DOG_NOISE, SoundId.WOOF),
    CAT(GameText.CAT, "animal/cat", GameText.CAT_NOISE, SoundId.MEOW),
    COW(GameText.COW, "animal/cow", GameText.COW_NOISE, SoundId.MOO),
    SHEEP(GameText.SHEEP, "animal/sheep", GameText.SHEEP_NOISE, SoundId.BAA);

    private final String displayName;
    private final String sprites;
    private final String noise;
    private final SoundId sound;

    PetKind(String displayName, String sprites, String noise, SoundId sound) {
        this.displayName = displayName;
        this.sprites = sprites;
        this.noise = noise;
        this.sound = sound;
    }

    public String displayName() {
        return displayName;
    }

    /** @return name of its walking pictures, without direction nor number */
    public String sprites() {
        return sprites;
    }

    /** @return what is read over its head when it makes itself heard */
    public String noise() {
        return noise;
    }

    /** @return how it sounds */
    public SoundId sound() {
        return sound;
    }

    /** @return true if it is bigger than a tile, and is drawn like people */
    boolean isBig() {
        return this == COW;
    }
}
