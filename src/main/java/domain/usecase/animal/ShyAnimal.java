package domain.usecase.animal;

import domain.model.text.Phrase;
import domain.usecase.entity.Surroundings;

/** An animal that harms nobody: it grazes about its place and runs from whoever gets close or hurts it. */
public abstract class ShyAnimal extends Animal {

    private final int strollSpeed;
    private final int runSpeed;
    private final ShyBrain shyness;

    /** How far it notices someone, and its pace grazing and running away. */
    protected record Nature(double sightTiles, int strollSpeed, int runSpeed) {
    }

    private record Look(String sprites, Phrase noise) {
    }

    /**
     * @param game    the place, not null
     * @param nature  how shy it is, not null
     * @param sprites its pictures, not null
     * @param noise   what is read over its head when it makes itself heard, not null
     */
    protected ShyAnimal(Surroundings game, Nature nature, String sprites, Phrase noise) {
        this(game, nature, new Look(sprites, noise), new ShyBrain(nature.sightTiles(), RANDOM));
    }

    private ShyAnimal(Surroundings game, Nature nature, Look look, ShyBrain brain) {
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
