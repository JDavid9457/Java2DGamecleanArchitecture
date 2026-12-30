package domain.usecase.animal;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.text.gateway.PhraseRepository;

/** An animal that harms nobody: it grazes about its place and runs from whoever gets close or hurts it. */
public abstract class ShyAnimalUseCase extends AnimalUseCase {

    private final int strollSpeed;
    private final int runSpeed;
    private final ShyBrainUseCase shyness;

    /** How far it notices someone, and its pace grazing and running away. */
    protected record Nature(double sightTiles, int strollSpeed, int runSpeed) {
    }

    private record Look(String sprites, PhraseRepository noise) {
    }

    /**
     * @param game    the place, not null
     * @param nature  how shy it is, not null
     * @param sprites its pictures, not null
     * @param noise   what is read over its head when it makes itself heard, not null
     */
    protected ShyAnimalUseCase(Surroundings game, Nature nature, String sprites, PhraseRepository noise) {
        this(game, nature, new Look(sprites, noise), new ShyBrainUseCase(nature.sightTiles(), RANDOM));
    }

    private ShyAnimalUseCase(Surroundings game, Nature nature, Look look, ShyBrainUseCase brain) {
        super(game, brain, look.sprites(), look.noise());
        shyness = brain;
        strollSpeed = nature.strollSpeed();
        runSpeed = nature.runSpeed();
        walkAt(strollSpeed);
    }

    /** Nobody is afraid of it: it hurts no one and robots do not shoot at it. */
    @Override
    public boolean isHostile() {
        return false;
    }

    @Override
    public void setAction() {
        super.setAction();
        walkAt(shyness.isScared() ? runSpeed : strollSpeed);
    }
}
