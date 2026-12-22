package coursach;

import coursach.polling.PollScheduler;
import coursach.polling.Task;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static java.util.concurrent.TimeUnit.*;
import static org.junit.jupiter.api.Assertions.*;

class SchedulerTest {
    private final ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(1);
    private final PollScheduler scheduler = new PollScheduler(pool);
    private final Task a = new Task("a", Map.of());
    private final Task b = new Task("b", Map.of());
    private final Task c = new Task("c", Map.of());

    @AfterEach
    void close() {
        scheduler.stop();
        pool.shutdown();
    }

    @Test
    void limitsConcurrencyAndDrainsActiveJobs() throws Exception {
        var started = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        var finished = new AtomicInteger();
        scheduler.start(2, 60, List.of(a, b, c), task -> {
            started.countDown();
            waitFor(release);
            finished.incrementAndGet();
        });
        try {
            assertTrue(started.await(5, SECONDS));
            assertEquals(2, pool.getActiveCount());
            var stop = CompletableFuture.runAsync(scheduler::stop);
            org.awaitility.Awaitility.await().until(() -> pool.getQueue().stream()
                    .allMatch(job -> ((Future<?>) job).isCancelled()));
            assertFalse(stop.isDone());
            release.countDown();
            stop.get(5, SECONDS);
            assertEquals(2, finished.get());
        } finally {
            release.countDown();
        }
    }

    @Test
    void delayStartsAfterCompletion() throws Exception {
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var next = new CompletableFuture<Long>();
        var end = new AtomicLong();
        scheduler.start(1, 1, List.of(a), task -> {
            if (end.get() == 0) {
                started.countDown();
                waitFor(release);
                end.set(System.nanoTime());
            } else {
                next.complete(System.nanoTime());
            }
        });
        assertTrue(started.await(5, SECONDS));
        CompletableFuture.delayedExecutor(250, MILLISECONDS).execute(release::countDown);
        assertTrue(next.get(6, SECONDS) - end.get() >= SECONDS.toNanos(1));
    }

    private static void waitFor(CountDownLatch latch) {
        try {
            if (!latch.await(15, SECONDS)) throw new AssertionError("Timeout");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
