package domain.usecase.entity;

import domain.contracts.Surroundings;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.text.GameText;

/** Whether the player is in the water. */
class Swimming {

    // Where the swimmer is seen, inside the player's tile. It fits in one: along any row of water the player swims
    private static final Box SWIMMER_AREA = new Box(6, 16, 36, 30);

    private final Surroundings game;
    private final Player player;
    private boolean swimming;

    /**
     * @param game   the place, not null
     * @param player who swims, not null
     */
    Swimming(Surroundings game, Player player) {
        this.game = game;
        this.player = player;
    }

    /** @return true while in the water */
    boolean isActive() {
        return swimming;
    }

    /** In the water only when all that is seen of the swimmer is clear of the shore; jumping in splashes. */
    void update() {
        Box swimmer = SWIMMER_AREA.movedBy(player.worldX(), player.worldY());
        boolean inWater = isWaterAt(swimmer.x(), swimmer.y()) && isWaterAt(swimmer.right(), swimmer.y())
                && isWaterAt(swimmer.x(), swimmer.bottom()) && isWaterAt(swimmer.right(), swimmer.bottom());
        if (inWater && !swimming) {
            game.events().playSound(SoundId.SPLASH);
            game.events().showMessage(GameText.SWIMMING.text());
            player.guard().lower();
        }
        swimming = inWater;
    }

    private boolean isWaterAt(int x, int y) {
        int tile = game.dimensions().tileSize();
        return game.tileMap().isWater(game.world().currentMap(), x / tile, y / tile);
    }
}
