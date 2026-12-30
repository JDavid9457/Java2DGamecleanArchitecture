package domain.usecase.monster;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.object.WorldObjectUseCase;

/** What a monster notices: how far things are, what is in its way and who it hunts. It only looks: nothing moves. */
public class MonsterSensesUseCase {

    private final MonsterUseCase monsterUseCase;
    private final Surroundings game;

    /**
     * @param monsterUseCase whose senses they are, not null
     * @param game           the place, not null
     */
    MonsterSensesUseCase(MonsterUseCase monsterUseCase, Surroundings game) {
        this.monsterUseCase = Objects.requireNonNull(monsterUseCase, "monster");
        this.game = Objects.requireNonNull(game, "game");
    }

    /** @return the tile it stands on */
    public GridPoint ownTile() {
        return tileOf(monsterUseCase);
    }

    /** @return the tile someone or something is on */
    public GridPoint tileOf(WorldObjectUseCase who) {
        Box box = who.solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        return new GridPoint(centerX(box) / tile, centerY(box) / tile);
    }

    /** @return who it hunts: the player, or a robot on their side that is closer to it (if it attacks machines) */
    public EntityUseCase prey() {
        EntityUseCase player = game.player();
        if (!monsterUseCase.attacksMachines()) {
            return player;
        }
        double toPlayer = tilesTo(player);
        return Arrays.stream(game.world().monstersHere())
                .filter(other -> other != null && other != monsterUseCase && other.isOnPlayersSide()
                && !other.isDying())
                .filter(other -> tilesTo(other) < toPlayer)
                .min(Comparator.comparingDouble(this::tilesTo)).orElse(player);
    }

    /**
     * @return how easy its prey is to notice: 1, or less if it is the player with silent boots. How far a
     *         monster that looks and listens notices them is multiplied by it
     */
    public double preyNoticeability() {
        return prey() == game.player() ? game.player().noticeability() : 1;
    }

    /** @return straight-line distance to its prey, in tiles */
    public double tilesToPrey() {
        return tilesTo(prey());
    }

    /** @return straight-line distance to the player, in tiles */
    public double tilesToPlayer() {
        return tilesTo(game.player());
    }

    /** @return straight-line distance to someone or something, in tiles */
    public double tilesTo(WorldObjectUseCase target) {
        return Math.hypot(dxTo(target), dyTo(target)) / game.dimensions().tileSize();
    }

    /** @return horizontal distance from its center to the player's, in pixels (negative: the player is left) */
    public int playerDx() {
        return dxTo(game.player());
    }

    int dxTo(WorldObjectUseCase target) {
        return centerX(target.solidBoxInWorld()) - centerX(monsterUseCase.solidBoxInWorld());
    }

    /** @return vertical distance from its center to the player's, in pixels (negative: the player is above) */
    public int playerDy() {
        return dyTo(game.player());
    }

    int dyTo(WorldObjectUseCase target) {
        return centerY(target.solidBoxInWorld()) - centerY(monsterUseCase.solidBoxInWorld());
    }

    /**
     * @return true if its prey is in its row or its column (within half a tile) with no solid
     *         tile in between: a straight throw would reach them
     */
    public boolean preyInClearLine() {
        return inClearLine(prey());
    }

    /**
     * @param target not null
     * @return true if a straight throw would reach them: in its row or its column, with no wall in between
     */
    public boolean inClearLine(EntityUseCase target) {
        int half = game.dimensions().tileSize() / 2;
        boolean inLine = Math.abs(dxTo(target)) <= half || Math.abs(dyTo(target)) <= half;
        return inLine && noWallBetween(target);
    }

    // Walks tile by tile from its center to the target's, looking for a solid tile
    private boolean noWallBetween(EntityUseCase target) {
        int tile = game.dimensions().tileSize();
        Box me = monsterUseCase.solidBoxInWorld();
        int col = centerX(me) / tile;
        int row = centerY(me) / tile;
        Box goal = target.solidBoxInWorld();
        int goalCol = centerX(goal) / tile;
        int goalRow = centerY(goal) / tile;
        while (col != goalCol || row != goalRow) {
            col += Integer.signum(goalCol - col);
            row += Integer.signum(goalRow - row);
            if (game.tileMap().isSolid(game.world().currentMap(), col, row)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param tiles how far it can see, &gt; 0
     * @return true if its prey is in front of it (the way it faces), lined up with it, that close
     *         and with no wall between
     */
    public boolean seesPrey(double tiles) {
        EntityUseCase prey = prey();
        boolean ahead = monsterUseCase.direction() == Direction.toward(dxTo(prey), dyTo(prey));
        return ahead && tilesTo(prey) <= tiles && inClearLine(prey);
    }

    /** @return true if its prey is somewhere ahead of it (not beside nor behind) with no wall in between */
    public boolean preyInFront() {
        EntityUseCase prey = prey();
        int ahead = dxTo(prey) * monsterUseCase.direction().dx() + dyTo(prey) * monsterUseCase.direction().dy();
        int aside = Math.abs(dxTo(prey) * monsterUseCase.direction().dy()) + Math.abs(dyTo(prey) * monsterUseCase
                .direction().dx());
        return ahead > 0 && aside <= ahead && noWallBetween(prey);
    }

    /**
     * @param tiles how far it looks, &gt; 0
     * @return the nearest monster of its map that is the player's enemy, if there is one that close
     */
    public Optional<EntityUseCase> nearestEnemyOfThePlayer(double tiles) {
        return Arrays.stream(game.world().monstersHere())
                .filter(other -> other != null && other != monsterUseCase && other.isHostile()
                && !other.isAnimal() && !other.isDying()).filter(other -> tilesTo(other) <= tiles)
                .min(Comparator.comparingDouble(this::tilesTo));
    }

    static int centerX(Box box) {
        return box.x() + box.width() / 2;
    }

    static int centerY(Box box) {
        return box.y() + box.height() / 2;
    }
}
