package coursach.polling;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Consumer;

@Component
public class PollScheduler {
    private final ScheduledThreadPoolExecutor pool;
    private final List<ScheduledFuture<?>> jobs = new ArrayList<>();
    private final ReentrantReadWriteLock gate = new ReentrantReadWriteLock(true);
    private volatile long generation;

    public PollScheduler(ScheduledThreadPoolExecutor pool) {
        this.pool = pool;
    }

    public synchronized void start(int n, int t, List<Task> tasks, Consumer<Task> action) {
        if (!jobs.isEmpty()) throw new IllegalStateException("Polling already started");
        pool.setCorePoolSize(Math.min(n, tasks.size()));
        long current = generation;
        for (Task task : tasks) {
            jobs.add(pool.scheduleWithFixedDelay(() -> {
                gate.readLock().lock();
                try {
                    // После stop старые задачи не должны попасть в новый запуск.
                    if (current == generation) action.accept(task);
                } finally {
                    gate.readLock().unlock();
                }
            }, 0, t, TimeUnit.SECONDS));
        }
    }

    @PreDestroy
    public synchronized void stop() {
        generation++;
        for (var job : jobs) job.cancel(false);
        // Ждём, пока все активные задачи закончат запись и отпустят readLock.
        gate.writeLock().lock();
        try {
            jobs.clear();
        } finally {
            gate.writeLock().unlock();
        }
    }
}
