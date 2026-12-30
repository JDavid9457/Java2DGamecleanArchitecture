package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.text.GameText;

/** Whether the player is in the water. */
class SwimmingUseCase {

    // Where the swimmer is seen, inside the player's tile. It fits in one: along any row of water the player swims
    private static final Box SWIMMER_AREA = new Box(6, 16, 36, 30);

    private final Surroundings game;
    private final PlayerUseCase playerUseCase;
    private boolean swimming;

    /**
     * @param game          the place, not null
     * @param playerUseCase who swims, not null
     */
    SwimmingUseCase(Surroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
    }

    /** @return true while in the water */
    boolean isActive() {
        return swimming;
    }

    /** In the water only when all that is seen of the swimmer is clear of the shore; jumping in splashes. */
    void update() {
        Box swimmer = SWIMMER_AREA.movedBy(playerUseCase.worldX(), playerUseCase.worldY());
        boolean inWater = isWaterAt(swimmer.x(), swimmer.y()) && isWaterAt(swimmer.right(), swimmer.y())
                && isWaterAt(swimmer.x(), swimmer.bottom()) && isWaterAt(swimmer.right(), swimmer.bottom());
        if (inWater && !swimming) {
            game.events().playSound(SoundId.SPLASH);
            game.events().showMessage(GameText.SWIMMING.text());
            playerUseCase.guard().lower();
        }
        swimming = inWater;
    }

    private boolean isWaterAt(int x, int y) {
        int tile = game.dimensions().tileSize();
        return game.tileMap().isWater(game.world().currentMap(), x / tile, y / tile);
    }
}
