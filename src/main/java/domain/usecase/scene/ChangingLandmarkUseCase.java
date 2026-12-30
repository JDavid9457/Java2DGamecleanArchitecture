package domain.usecase.scene;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.game.Sprite;
import domain.model.scene.LandmarkKind;

/** A landmark that looks different once something has happened. */
public class ChangingLandmarkUseCase extends LandmarkUseCase {

    private final BooleanSupplier isChanged;
    private final Sprite after;

    /**
     * @param game      the place, not null
     * @param kind      what it is, not null
     * @param errand    what can be done with it, not null
     * @param isChanged tells whether it has already happened, not null
     */
    public ChangingLandmarkUseCase(Surroundings game, LandmarkKind kind, Errand errand, BooleanSupplier isChanged) {
        super(game, kind, errand);
        this.isChanged = Objects.requireNonNull(isChanged, "isChanged");
        after = kind.after();
    }

    @Override
    public void setAction() {
        super.setAction();
        if (isChanged.getAsBoolean()) {
            look().useFramesForAllDirections(after, after);
        }
    }
}
