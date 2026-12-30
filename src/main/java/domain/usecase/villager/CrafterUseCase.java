package domain.usecase.villager;

import java.util.Objects;

import domain.model.craft.Bench;
import domain.model.villager.Neighbour;
import domain.usecase.entity.gateway.Surroundings;

/** Someone of the village who makes things: talking to them opens their bench. */
public class CrafterUseCase extends VillagerUseCase {

    private final Bench bench;

    /**
     * @param game  the place, not null
     * @param who   who it is, not null
     * @param bench what they know how to make, not null
     */
    public CrafterUseCase(Surroundings game, Neighbour who, Bench bench) {
        super(game, who);
        this.bench = Objects.requireNonNull(bench, "bench");
    }

    @Override
    public void speak() {
        face(game.player().direction().opposite());
        game.openCrafting(bench);
    }
}
