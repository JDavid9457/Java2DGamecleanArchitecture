package infrastructure.entrypoints.loop;

import java.util.Objects;

/**
 * Runs the game at a fixed number of frames per second on its own thread:
 * every frame it calls update() (game logic) and then render() (drawing).
 * If the computer falls behind, some frames are updated but not drawn: the
 * picture jumps a little, but the game does not go in slow motion.
 */
public class GameLoop implements Runnable {

    /** What the loop runs every frame. */
    public interface Frame {
        void update();

        void render();
    }

    private static final String THREAD_NAME = "game-loop";
    private static final long NANOS_PER_SECOND = 1_000_000_000L;
    private static final long NANOS_PER_MILLI = 1_000_000L;
    // If we are more than this many frames late, skip them instead of running them all
    private static final int MAX_FRAMES_BEHIND = 5;
    // However slow the computer is, one frame of every few is drawn
    private static final int MAX_NOT_DRAWN = 3;

    private final Frame frame;
    private final long frameNanos;
    private volatile boolean running = true;

    /**
     * @param frame what to run each frame, not null
     * @param fps   frames per second, &gt;= 1
     * @throws NullPointerException     if frame is null
     * @throws IllegalArgumentException if fps is less than 1
     */
    public GameLoop(Frame frame, int fps) {
        this.frame = Objects.requireNonNull(frame, "frame");
        if (fps < 1) {
            throw new IllegalArgumentException("fps must be >= 1 but was " + fps);
        }
        this.frameNanos = NANOS_PER_SECOND / fps;
    }

    /**
     * Starts the loop on a new thread.
     *
     * @param onCrash called if update() or render() throws, not null
     */
    public void start(Thread.UncaughtExceptionHandler onCrash) {
        running = true;
        Thread thread = new Thread(this, THREAD_NAME);
        thread.setUncaughtExceptionHandler(Objects.requireNonNull(onCrash, "onCrash"));
        thread.start();
    }

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        long nextFrame = System.nanoTime();
        int notDrawn = 0;

        while (running) {
            long now = System.nanoTime();
            if (now < nextFrame) {
                waitUntil(nextFrame, now);
                continue;
            }

            frame.update();
            nextFrame = scheduleNext(nextFrame, now);
            // The next one should have begun already: drawing this one would only make it later
            boolean late = System.nanoTime() >= nextFrame;
            if (late && notDrawn < MAX_NOT_DRAWN) {
                notDrawn++;
            } else {
                frame.render();
                notDrawn = 0;
            }
        }
    }

    private long scheduleNext(long previousFrame, long now) {
        long next = previousFrame + frameNanos;
        boolean farBehind = now - next > frameNanos * MAX_FRAMES_BEHIND;
        return farBehind ? now : next;
    }

    // Sleep instead of spinning so the game does not use a whole CPU core
    private static void waitUntil(long target, long now) {
        long millis = (target - now) / NANOS_PER_MILLI;
        if (millis <= 1) {
            Thread.onSpinWait();
            return;
        }
        try {
            Thread.sleep(millis - 1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
