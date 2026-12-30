package domain.usecase.villager;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.game.TileLocation;
import domain.model.geometry.Box;
import domain.model.villager.Neighbour;

/**
 * Someone of the village: they stroll near the place they were put at, talk to
 * the player, may want something from them, and go home at night.
 */
public class VillagerUseCase extends StrollerUseCase {

    private static final int STEPS = 8;
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    private final Neighbour who;
    private final Errand errand;

    /** Someone who wants nothing. */
    public VillagerUseCase(Surroundings game, Neighbour who) {
        this(game, who, Errand.NONE);
    }

    /**
     * @param game   the place, not null
     * @param who    who it is, not null
     * @param errand what they want from the player, not null
     */
    public VillagerUseCase(Surroundings game, Neighbour who, Errand errand) {
        super(game);
        this.who = Objects.requireNonNull(who, "who");
        this.errand = Objects.requireNonNull(errand, "errand");
        name = who.displayName();
        solidArea = SOLID_AREA;
        look().useFigureSprites(who.sprites(), STEPS);
        dialogues = who.dialogues()::lines;
    }

    @Override
    public void speak() {
        Optional<String> wish = errand.talk();
        if (wish.isEmpty()) {
            super.speak();
            return;
        }
        events().showDialogue(wish.get());
        direction = game.player().direction().opposite();
    }

    @Override
    public Optional<TileLocation> home() {
        return Optional.of(who.home());
    }
}
