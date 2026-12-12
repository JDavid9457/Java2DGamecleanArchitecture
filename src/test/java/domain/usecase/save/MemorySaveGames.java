package domain.usecase.save;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import domain.model.gateways.SaveGameRepository;
import domain.model.save.SaveGame;

/** Saved games kept in memory, for the tests. */
final class MemorySaveGames implements SaveGameRepository {

    final Map<Integer, SaveGame> slots = new HashMap<>();

    @Override
    public boolean exists(int slot) {
        return slots.containsKey(slot);
    }

    @Override
    public Optional<SaveGame> load(int slot) {
        return Optional.ofNullable(slots.get(slot));
    }

    @Override
    public void save(int slot, SaveGame game) {
        slots.put(slot, game);
    }
}
