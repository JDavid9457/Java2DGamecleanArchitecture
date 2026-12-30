package domain.usecase.entity;

import java.util.function.Predicate;

import domain.contracts.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.EntityType;
import domain.model.geometry.Box;
import domain.model.pathfinding.GridPoint;
import domain.usecase.world.CollisionChecker;
import domain.usecase.world.Refuge;

/** What somebody bumps into with their next step, and what happens then. */
class Contact {

    private final Entity who;
    private final Surroundings game;

    /**
     * @param who  who walks, not null
     * @param game the place, not null
     */
    Contact(Entity who, Surroundings game) {
        this.who = who;
        this.game = game;
    }

    /** Looks at their next step: whatever is in the way blocks it, and touching somebody may hurt. */
    void check() {
        who.collisionOn = false;
        game.collisionChecker().checkTile(who);
        game.collisionChecker().checkObject(who, false);
        game.collisionChecker().checkEntity(who, game.world().npcs);
        int touched = game.collisionChecker().checkEntity(who, game.world().monsters);
        game.collisionChecker().checkEntity(who, game.world().interactiveTiles);
        // The player's own robots and the player let each other pass
        boolean contactPlayer = !who.isOnPlayersSide() && game.collisionChecker().checkPlayer(who);

        if (who.type == EntityType.MONSTER && contactPlayer) {
            game.player().combat().takeHit(who);
        }
        if (isEnteringRefuge()) {
            who.block();
        }
        if (who.type == EntityType.MONSTER && touched != CollisionChecker.NO_HIT) {
            touch(game.world().monstersHere()[touched]);
        }
    }

    /** @return the tiles it does not walk through, even if there is nothing there; never null */
    Predicate<GridPoint> tilesItAvoids() {
        int map = game.world().currentMap();
        GridPoint here = tileAfter(0);
        return tile -> who.staysOutOfRefuges() && Refuge.ANY.isFurtherIn(map, here, tile);
    }

    private boolean isEnteringRefuge() {
        return who.staysOutOfRefuges() && tilesItAvoids().test(tileAfter(who.speed));
    }

    // The tile its middle would be on after so many pixels ahead
    private GridPoint tileAfter(int pixels) {
        Box box = who.solidBoxInWorld();
        return Refuge.tileAt(game.dimensions().tileSize(), box.x() + box.width() / 2 + who.direction.dx() * pixels,
                box.y() + box.height() / 2 + who.direction.dy() * pixels);
    }

    // An enemy that bumps into a robot on the player's side hurts it
    private void touch(Entity other) {
        if (who.isHostile() && who.attacksMachines() && other.isOnPlayersSide()) {
            game.player().combat().hurtAlly(other, new PlayerCombat.Hit(who.attack, 0, Impact.of(who, Edge.BLUNT)));
        }
    }
}
