package domain.usecase.save;

import domain.model.save.SaveGame;
import domain.model.save.SlotSummary;

/** Reads, from a saved game, what the list of saved games shows about it. */
final class SlotSummariesUseCase {

    private SlotSummariesUseCase() {
    }

    /** @return the summary of a game that can be loaded; values missing from an older save are 0 or "" */
    static SlotSummary of(int slot, SaveGame game) {
        String savedAt = game.section(SaveGameUseCase.META).getString(SaveGameUseCase.SAVED_AT, "");
        long seconds = Math.max(0, game.section(PlayTimeUseCase.KEY).getInt(PlayTimeUseCase.SECONDS, 0));
        int level = Math.max(0, game.section(PlayerSaveUseCase.KEY).getInt(PlayerSaveUseCase.LEVEL, 0));
        int map = Math.max(0, game.section(WorldSaveUseCase.KEY).getInt(WorldSaveUseCase.MAP, 0));
        return new SlotSummary(slot, SlotSummary.Status.SAVED, savedAt, seconds, level, map);
    }
}
