package infrastructure.drivenadapters.audio;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Does the slow work of a sound channel, in order, on a thread of its own. It does not keep the game open. */
class SoundThread {

    /** With this many tasks waiting, a sound would be heard too late to make sense. */
    static final int MOST_WAITING = 4;

    private final AtomicInteger waiting = new AtomicInteger();
    private final ExecutorService worker;

    /** @param name of the thread, not null */
    SoundThread(String name) {
        Objects.requireNonNull(name, "name");
        worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, name);
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Does it when everything asked before is done; returns at once. */
    void run(Runnable task) {
        Objects.requireNonNull(task, "task");
        waiting.incrementAndGet();
        worker.execute(() -> {
            waiting.decrementAndGet();
            task.run();
        });
    }

    /**
     * Like {@link #run}, but forgets the task if too many are waiting.
     *
     * @return false if it was forgotten
     */
    boolean runUnlessBusy(Runnable task) {
        if (waiting.get() >= MOST_WAITING) {
            return false;
        }
        run(task);
        return true;
    }
}
