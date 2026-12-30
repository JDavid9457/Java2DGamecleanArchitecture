package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.model.errand.Errand;
import domain.usecase.animal.Pet;
import domain.usecase.entity.Surroundings;

/** An animal with a collar of VEGA: once she translates, it talks; until then it is like any other. */
public class CollaredPet extends Pet {

    private final Errand errand;

    /**
     * @param game the place, not null
     * @param who  which one, not null
     */
    public CollaredPet(Surroundings game, Collar who) {
        super(game, Objects.requireNonNull(who, "who").kind());
        errand = new CollarErrand(game, who);
        name = who.title();
        look().useWalkSprites(who.sprites());
    }

    @Override
    public void speak() {
        super.speak();
        Optional<String> words = errand.talk();
        words.ifPresent(events()::showDialogue);
    }
}
