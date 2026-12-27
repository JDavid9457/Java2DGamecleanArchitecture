package infrastructure.drivenadapters.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/** The game does not wait for a sound to be opened. */
class SoundThreadTest {

    private final SoundThread thread = new SoundThread("test-sounds");
    private final CountDownLatch slowSound = new CountDownLatch(1);
    private final CountDownLatch started = new CountDownLatch(1);
    private final List<Integer> done = new CopyOnWriteArrayList<>();

    private void beginSlowSound() throws InterruptedException {
        thread.run(() -> {
            started.countDown();
            await(slowSound);
        });
        assertTrue(started.await(5, TimeUnit.SECONDS));
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void theCallerGoesOnWhileASoundIsOpenedAndTheOrderIsKept() throws InterruptedException {
        beginSlowSound();
        CountDownLatch end = new CountDownLatch(1);
        thread.run(() -> done.add(1));
        thread.run(() -> done.add(2));
        thread.run(end::countDown);
        assertTrue(done.isEmpty());

        slowSound.countDown();

        await(end);
        assertEquals(List.of(1, 2), done);
    }

    @Test
    void soundsThatWouldBeHeardTooLateAreForgotten() throws InterruptedException {
        beginSlowSound();
        for (int i = 0; i < SoundThread.MOST_WAITING; i++) {
            assertTrue(thread.runUnlessBusy(() -> done.add(0)));
        }

        assertFalse(thread.runUnlessBusy(() -> done.add(1)));

        slowSound.countDown();
    }
}
