package infrastructure.entrypoints.mouse;

import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Function;

import domain.model.game.PointerEvent;

/**
 * Only records mouse input; it does not change the game.
 *
 * Like the KeyHandler, Swing calls it on its own thread (the EDT): it stores
 * each event, already in game pixels, in a thread-safe queue that the game
 * thread empties once per frame (see domain.usecase.input.InputDispatcherUseCase).
 */
public class MouseHandler extends MouseAdapter {

    private final Function<Point, Optional<Point>> toGame;
    private final Queue<PointerEvent> events = new ConcurrentLinkedQueue<>();

    /**
     * @param toGame turns a point of the panel into a point of the game
     *               picture; empty if it is outside the picture. Not null
     * @throws NullPointerException if toGame is null
     */
    public MouseHandler(Function<Point, Optional<Point>> toGame) {
        this.toGame = Objects.requireNonNull(toGame, "toGame");
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        record(PointerEvent.Type.MOVE, e.getPoint());
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        record(PointerEvent.Type.MOVE, e.getPoint());
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) {
            record(PointerEvent.Type.CLICK, e.getPoint());
        }
    }

    /** The oldest mouse event not yet handled, or null if there is none. */
    public PointerEvent poll() {
        return events.poll();
    }

    // Points on the black bars are not part of the game: they are ignored
    void record(PointerEvent.Type type, Point panelPoint) {
        toGame.apply(panelPoint).ifPresent(point -> events.add(new PointerEvent(type, point.x, point.y)));
    }
}
