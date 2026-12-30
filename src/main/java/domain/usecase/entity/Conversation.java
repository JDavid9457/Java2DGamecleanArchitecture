package domain.usecase.entity;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

import domain.contracts.Surroundings;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;

/**
 * Who the player is talking to when Enter is pressed. They do not have to be
 * touching: whoever is a step away, or right in front, hears them. That way
 * nobody gets shot at because the player stood a little too far to talk.
 */
class Conversation {

    // In front they are heard one tile away; beside or behind, half a tile
    private static final int TILES_AHEAD = 1;

    private final Surroundings game;
    private final Player player;

    /**
     * @param game   the place, not null
     * @param player who talks, not null
     */
    Conversation(Surroundings game, Player player) {
        this.game = game;
        this.player = player;
    }

    /**
     * Talks to whoever is nearest, if there is somebody near enough.
     *
     * @return true if there was somebody
     */
    boolean talkToTheNearest() {
        Optional<Entity> listener = nearest();
        listener.ifPresent(this::talkTo);
        return listener.isPresent();
    }

    private void talkTo(Entity who) {
        Box me = player.solidBoxInWorld();
        if (!reachAhead(me).intersects(who.solidBoxInWorld())) {
            Box them = who.solidBoxInWorld();
            player.face(Direction.toward(them.x() + them.width() / 2 - me.x() - me.width() / 2,
                    them.y() + them.height() / 2 - me.y() - me.height() / 2));
        }
        who.speak();
    }

    // The big things (a wreck, the truck) have to be touched: standing near them is not talking to them
    private Optional<Entity> nearest() {
        Box me = player.solidBoxInWorld();
        Box ahead = reachAhead(me);
        Box around = reachAround(me);
        return Arrays.stream(game.world().npcsHere())
                .filter(who -> who != null && !who.isObstacle() && !who.isDying())
                .filter(who -> ahead.intersects(who.solidBoxInWorld()) || around.intersects(who.solidBoxInWorld()))
                .min(Comparator.comparingInt(who -> distance(me, who.solidBoxInWorld())));
    }

    private Box reachAhead(Box me) {
        int reach = TILES_AHEAD * game.dimensions().tileSize();
        int dx = player.direction().dx() * reach;
        int dy = player.direction().dy() * reach;
        return new Box(me.x() + Math.min(dx, 0), me.y() + Math.min(dy, 0),
                me.width() + Math.abs(dx), me.height() + Math.abs(dy));
    }

    private Box reachAround(Box me) {
        int reach = game.dimensions().tileSize() / 2;
        return new Box(me.x() - reach, me.y() - reach, me.width() + 2 * reach, me.height() + 2 * reach);
    }

    // From centre to centre, twice as long: no halves
    private static int distance(Box one, Box other) {
        return Math.abs(2 * one.x() + one.width() - 2 * other.x() - other.width())
                + Math.abs(2 * one.y() + one.height() - 2 * other.y() - other.height());
    }
}
