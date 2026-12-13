package domain.usecase.save;

import domain.model.save.SaveGame;
import domain.model.save.SlotSummary;

/** Reads, from a saved game, what the list of saved games shows about it. */
final class SlotSummaries {

    private SlotSummaries() {
    }

    /** @return the summary of a game that can be loaded; values missing from an older save are 0 or "" */
    static SlotSummary of(int slot, SaveGame game) {
        String savedAt = game.section(SaveGameUseCase.META).getString(SaveGameUseCase.SAVED_AT, "");
        long seconds = Math.max(0, game.section(PlayTime.KEY).getInt(PlayTime.SECONDS, 0));
        int level = Math.max(0, game.section(PlayerSave.KEY).getInt(PlayerSave.LEVEL, 0));
        int map = Math.max(0, game.section(WorldSave.KEY).getInt(WorldSave.MAP, 0));
        return new SlotSummary(slot, SlotSummary.Status.SAVED, savedAt, seconds, level, map);
    }
}
