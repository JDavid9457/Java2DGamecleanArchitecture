package domain.usecase.quest;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.ErrandState;
import domain.model.game.GameMap;
import domain.model.game.TileLocation;
import domain.model.text.StoryText;
import domain.usecase.entity.PlayerUseCase;

/** Looking for the nine animals with a collar: how many are left, and where the nearest one is. */
final class CollarHuntUseCase {

    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final TileLocation FARM_DOOR = new TileLocation(WORLD, 35, 67);

    private final Surroundings game;

    /** @param game the place, not null */
    CollarHuntUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** @return true if the player carries what that animal wants, or it wants nothing */
    static boolean isReady(CollarUseCase who, PlayerUseCase playerUseCase) {
        return who.favour().map(favour -> favour.wanted().isEnough(playerUseCase)).orElse(true);
    }

    /** @return true once all of them have nothing left to ask for */
    boolean isOver() {
        return left().isEmpty();
    }

    /** @return "Collars: 3/9" */
    String progress() {
        int all = CollarUseCase.values().length;
        return StoryText.COLLARS_PROGRESS.formatted(all - left().size(), all);
    }

    /**
     * @return the nearest animal that has something new to say, or the door of its house; if all of them are
     *         waiting for something the player does not have, the nearest of those; empty if there is none left
     */
    Optional<TileLocation> target() {
        List<CollarUseCase> left = left();
        List<CollarUseCase> news = left.stream().filter(this::hasNews).toList();
        return (news.isEmpty() ? left : news).stream().map(this::wayTo).min(Comparator.comparingDouble(this::tilesTo));
    }

    private List<CollarUseCase> left() {
        return Stream.of(CollarUseCase.values()).filter(who -> stateOf(who) != ErrandState.DONE).toList();
    }

    private ErrandState stateOf(CollarUseCase who) {
        return game.errands().state(who.errand());
    }

    private boolean hasNews(CollarUseCase who) {
        return stateOf(who) == ErrandState.NOT_ASKED || isReady(who, game.player());
    }

    private TileLocation wayTo(CollarUseCase who) {
        int map = who.place().map();
        if (map == WORLD || map == game.world().currentMap()) {
            return who.place();
        }
        return map == GameMap.LABORATORY.ordinal() ? StoryGuideUseCase.LABORATORY_DOOR : FARM_DOOR;
    }

    // Whatever is on another map is farther than anything on this one
    private double tilesTo(TileLocation there) {
        if (there.map() != game.world().currentMap()) {
            return Double.MAX_VALUE;
        }
        double tile = game.dimensions().tileSize();
        return Math.hypot(game.player().worldX() / tile - there.col(), game.player().worldY() / tile - there.row());
    }
}
