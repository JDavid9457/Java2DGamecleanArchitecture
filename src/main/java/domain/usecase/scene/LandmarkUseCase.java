package domain.usecase.scene;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.EntityType;
import domain.model.errand.gateway.Errand;
import domain.model.scene.LandmarkKind;
import domain.usecase.entity.EntityUseCase;

/** Something big that never moves; looking at it (Enter) says something, or does what its errand says. */
public class LandmarkUseCase extends EntityUseCase {

    private final LandmarkKind kind;
    private final int footY;
    private final Errand errand;

    /** Something that is only to be looked at. */
    public LandmarkUseCase(Surroundings game, LandmarkKind kind) {
        this(game, kind, Errand.NONE);
    }

    /**
     * @param game   the place, not null
     * @param kind   what it is, not null
     * @param errand what can be done with it, not null
     */
    public LandmarkUseCase(Surroundings game, LandmarkKind kind, Errand errand) {
        super(game);
        this.kind = Objects.requireNonNull(kind, "kind");
        this.errand = Objects.requireNonNull(errand, "errand");
        type = EntityType.NPC;
        name = kind.title();
        solidArea = kind.look().solidArea();
        footY = kind.look().footY();
        dialogues = kind::words;
        look().useFramesForAllDirections(kind.look().picture(), kind.look().picture());
    }

    /** @return what it is */
    public LandmarkKind kind() {
        return kind;
    }

    @Override
    public void setAction() {
        standStill = true;
    }

    @Override
    public void speak() {
        errand.talk().ifPresentOrElse(events()::showDialogue, super::speak);
    }

    @Override
    public boolean isObstacle() {
        return true;
    }

    @Override
    public boolean comesOutAtNight() {
        return true;
    }

    // A bottle or a stone does nothing to it
    @Override
    public void makeDizzy(int time) {
        // It is a thing
    }

    @Override
    public int depth() {
        return worldY + footY;
    }
}
