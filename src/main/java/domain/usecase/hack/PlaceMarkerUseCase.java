package domain.usecase.hack;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.PlayerUseCase;

/** The tile the player is pointing at to send a robot there; it never leaves the screen nor the map. */
class PlaceMarkerUseCase {

    private final PlayerSurroundings game;
    private GridPoint place;

    /** It starts on the tile of the player. */
    PlaceMarkerUseCase(PlayerSurroundings game) {
        this.game = game;
        int half = game.dimensions().tileSize() / 2;
        this.place = tileAt(game.player().worldX() + half, game.player().worldY() + half);
    }

    GridPoint place() {
        return place;
    }

    /** One tile that way, if it is still on the screen. */
    void move(Direction way) {
        tryPlace(place.col() + way.dx(), place.row() + way.dy());
    }

    /** To the tile under that point of the screen, in pixels. */
    void pointAt(int x, int y) {
        PlayerUseCase playerUseCase = game.player();
        int tile = game.dimensions().tileSize();
        tryPlace(Math.floorDiv(x - playerUseCase.screenX + playerUseCase.worldX(), tile),
                Math.floorDiv(y - playerUseCase.screenY + playerUseCase.worldY(), tile));
    }

    /** @return true if a robot can stand there */
    boolean isFree() {
        int map = game.world().currentMap();
        return !game.tileMap().isSolid(map, place.col(), place.row())
                && !game.tileMap().isWater(map, place.col(), place.row());
    }

    private void tryPlace(int col, int row) {
        int tile = game.dimensions().tileSize();
        int screenX = col * tile - game.player().worldX() + game.player().screenX;
        int screenY = row * tile - game.player().worldY() + game.player().screenY;
        boolean onScreen = screenX > -tile / 2 && screenX < game.dimensions().screenWidth() - tile / 2
                && screenY > -tile / 2 && screenY < game.dimensions().screenHeight() - tile / 2;
        if (onScreen && game.tileMap().contains(game.world().currentMap(), col, row)) {
            place = new GridPoint(col, row);
        }
    }

    private GridPoint tileAt(int x, int y) {
        int tile = game.dimensions().tileSize();
        return new GridPoint(x / tile, y / tile);
    }
}
