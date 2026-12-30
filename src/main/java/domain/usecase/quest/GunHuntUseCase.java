package domain.usecase.quest;

import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.text.StoryText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.monster.RecruitUseCase;
import domain.usecase.object.WorldObjectUseCase;

/**
 * The player needs a gun, and the recruit by the desert has one. Any other
 * will do: that of another soldier, or one they already had.
 */
final class GunHuntUseCase {

    private static final int WORLD = GameMap.WORLD.ordinal();
    // A new recruit is not seen appearing
    private static final int OUT_OF_SIGHT_TILES = 14;

    private final Surroundings game;

    GunHuntUseCase(Surroundings game) {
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

    private Stream<WorldObjectUseCase> gunsLying() {
        return Stream.of(game.world().objects[WORLD]).filter(GunUseCase.class::isInstance)
                .map(WorldObjectUseCase.class::cast);
    }

    private static boolean hasGun(PlayerUseCase playerUseCase) {
        return playerUseCase.equipment().weapon() instanceof GunUseCase
                || playerUseCase.inventory().items().stream().anyMatch(GunUseCase.class::isInstance);
    }

    private Stream<WorldObjectUseCase> recruits() {
        return Stream.of(game.world().monsters[WORLD])
                .filter(monster -> monster instanceof RecruitUseCase
                && !monster.isDying()).map(WorldObjectUseCase.class::cast);
    }

    private boolean isOutOfSight() {
        double tile = game.dimensions().tileSize();
        TileLocation post = StoryGuideUseCase.DESERT_EDGE;
        return game.world().currentMap() != WORLD || Math.hypot(game.player().worldX() / tile - post.col(),
                game.player().worldY() / tile - post.row()) > OUT_OF_SIGHT_TILES;
    }

    private void sendRecruit() {
        int tile = game.dimensions().tileSize();
        RecruitUseCase recruitUseCase = new RecruitUseCase(game);
        recruitUseCase.moveTo(StoryGuideUseCase.DESERT_EDGE.col() * tile, StoryGuideUseCase.DESERT_EDGE.row() * tile);
        game.world().addMonster(WORLD, recruitUseCase);
    }
}
