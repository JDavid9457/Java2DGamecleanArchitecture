package domain.usecase.save;

import java.util.Objects;
import java.util.stream.Stream;

import domain.model.errand.ErrandId;
import domain.model.errand.ErrandLog;
import domain.model.errand.ErrandState;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;

/** What the player has been asked to do. An older save, without it, starts with nothing asked. */
public class ErrandSaveUseCase implements Saveable {

    private static final String KEY = "errands";

    private final ErrandLog errands;

    /** @param errands what is saved, not null */
    public ErrandSaveUseCase(ErrandLog errands) {
        this.errands = Objects.requireNonNull(errands, "errands");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        for (ErrandId errand : ErrandId.values()) {
            out.putString(errand.name(), errands.state(errand).name());
        }
    }

    // A state nobody knows (a damaged save) is as if it had not been asked
    @Override
    public void readFrom(SaveSection in) {
        errands.clear();
        for (ErrandId errand : ErrandId.values()) {
            String saved = in.getString(errand.name(), "");
            Stream.of(ErrandState.values()).filter(state -> state.name().equals(saved)).findFirst()
                    .ifPresent(state -> errands.set(errand, state));
        }
    }
}
