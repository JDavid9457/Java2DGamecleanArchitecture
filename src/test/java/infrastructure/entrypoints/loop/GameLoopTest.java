package infrastructure.entrypoints.loop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.Test;

class GameLoopTest {

    private static final int FPS = 50;
    private static final int UPDATES = 40;
    private static final long NANOS_PER_MILLI = 1_000_000L;

    // Counts what the loop runs and stops it after some updates
    private static final class Counter implements GameLoop.Frame {
        private final long drawingNanos;
        private GameLoop loop;
        private int updates;
        private int renders;

        Counter(long drawingMillis) {
            this.drawingNanos = drawingMillis * NANOS_PER_MILLI;
        }

        @Override
        public void update() {
            updates++;
            if (updates == UPDATES) {
                loop.stop();
            }
        }

        @Override
        public void render() {
            renders++;
            long end = System.nanoTime() + drawingNanos;
            while (System.nanoTime() < end) {
                LockSupport.parkNanos(end - System.nanoTime());
            }
        }
    }

    private static Counter play(long drawingMillis) {
        Counter counter = new Counter(drawingMillis);
        counter.loop = new GameLoop(counter, FPS);
        counter.loop.run();
        assertEquals(UPDATES, counter.updates);
        return counter;
    }

    // Drawing takes two frames: if every one were drawn, the game would run at half its speed
    @Test
    void whenDrawingIsSlowSomeFramesAreNotDrawnAndTheGameKeepsItsSpeed() {
        long start = System.nanoTime();

        Counter counter = play(40);

        long millis = (System.nanoTime() - start) / NANOS_PER_MILLI;
        assertTrue(counter.renders < UPDATES * 3 / 4, "drawn " + counter.renders);
        assertTrue(millis < UPDATES * 40, "it took " + millis + " ms");
    }

    @Test
    void howeverSlowItIsSomethingIsDrawn() {
        assertTrue(play(100).renders >= UPDATES / 4 - 1);
    }

    @Test
    void theFramesPerSecondMustBePositive() {
        Counter counter = new Counter(0);
        assertThrows(IllegalArgumentException.class, () -> new GameLoop(counter, 0));
    }
}
