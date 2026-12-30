package domain.usecase.animal;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.animal.PetKind;
import domain.model.geometry.Box;
import domain.usecase.villager.StrollerUseCase;

/**
 * A domestic animal: it strolls about its place day and night, answers with its
 * noise when it is spoken to, and nobody can hurt it.
 */
public class PetUseCase extends StrollerUseCase {

    private static final int BIG_STEPS = 2;
    private static final Box SMALL_BODY = new Box(10, 20, 28, 26);
    private static final Box BIG_BODY = new Box(4, 14, 40, 32);

    private final PetKind kind;

    /**
     * @param game the place, not null
     * @param kind which animal it is, not null
     */
    public PetUseCase(Surroundings game, PetKind kind) {
        super(game);
        this.kind = Objects.requireNonNull(kind, "kind");
        name = kind.displayName();
        solidArea = kind.isBig() ? BIG_BODY : SMALL_BODY;
        if (kind.isBig()) {
            look().useFigureSprites(kind.sprites(), BIG_STEPS);
        } else {
            look().useWalkSprites(kind.sprites());
        }
    }

    // No window to close: it is only heard
    @Override
    public void speak() {
        speech().say(kind.noise().text());
        events().playSound(kind.sound());
        direction = game.player().direction().opposite();
    }

    @Override
    public boolean comesOutAtNight() {
        return true;
    }
}
