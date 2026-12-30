package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.usecase.animal.PetUseCase;

/** An animal with a collar of VEGA: once she translates, it talks; until then it is like any other. */
public class CollaredPetUseCase extends PetUseCase {

    private final Errand errand;

    /**
     * @param game the place, not null
     * @param who  which one, not null
     */
    public CollaredPetUseCase(Surroundings game, CollarUseCase who) {
        super(game, Objects.requireNonNull(who, "who").kind());
        errand = new CollarErrandUseCase(game, who);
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
