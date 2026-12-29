package domain.usecase.quest;

import java.util.Optional;
import java.util.stream.Stream;

import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Gun;
import domain.usecase.monster.Recruit;
import domain.usecase.object.WorldObject;
import domain.usecase.text.StoryText;

/**
 * The player needs a gun, and the recruit by the desert has one. Any other
 * will do: that of another soldier, or one they already had.
 */
final class GunHunt {

    private static final int WORLD = GameMap.WORLD.ordinal();
    // A new recruit is not seen appearing
    private static final int OUT_OF_SIGHT_TILES = 14;

    private final Surroundings game;

    GunHunt(Surroundings game) {
        this.game = game;
    }

    /** One frame while they are after it. */
    void update() {
        if (hasGun(game.player())) {
            game.quests().advance();
            game.events().playSound(SoundId.FANFARE);
            game.events().showMessage(StoryText.GUN_TAKEN.text());
        } else if (target().isEmpty() && isOutOfSight()) {
            sendRecruit();
        }
    }

    /** @return where there is a gun: lying on the ground, or in the hands of the recruit; empty if there is none */
    Optional<TileLocation> target() {
        int tile = game.dimensions().tileSize();
        return Stream.concat(gunsLying(), recruits()).findFirst()
                .map(there -> new TileLocation(WORLD, there.worldX() / tile, there.worldY() / tile));
    }

    private Stream<WorldObject> gunsLying() {
        return Stream.of(game.world().objects[WORLD]).filter(Gun.class::isInstance).map(WorldObject.class::cast);
    }

    private static boolean hasGun(Player player) {
        return player.equipment().weapon() instanceof Gun
                || player.inventory().items().stream().anyMatch(Gun.class::isInstance);
    }

    private Stream<WorldObject> recruits() {
        return Stream.of(game.world().monsters[WORLD])
                .filter(monster -> monster instanceof Recruit && !monster.isDying()).map(WorldObject.class::cast);
    }

    private boolean isOutOfSight() {
        double tile = game.dimensions().tileSize();
        TileLocation post = StoryGuide.DESERT_EDGE;
        return game.world().currentMap() != WORLD || Math.hypot(game.player().worldX() / tile - post.col(),
                game.player().worldY() / tile - post.row()) > OUT_OF_SIGHT_TILES;
    }

    private void sendRecruit() {
        int tile = game.dimensions().tileSize();
        Recruit recruit = new Recruit(game);
        recruit.moveTo(StoryGuide.DESERT_EDGE.col() * tile, StoryGuide.DESERT_EDGE.row() * tile);
        game.world().addMonster(WORLD, recruit);
    }
}
